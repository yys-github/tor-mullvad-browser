/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

use nserror::{nsresult, NS_ERROR_NET_TIMEOUT, NS_ERROR_UNEXPECTED, NS_OK};
use nsstring::nsCStringLike;
use std::{
    cell::Cell,
    time::{Duration, Instant},
};
use tor_service::gtest::*;
use xpcom::interfaces::{
    nsIServerSocket, nsIServerSocketListener, nsISocketTransport, nsIThreadManager,
};
use xpcom::{create_instance, get_service, RefPtr};

// Actually used (we implement it), but the compiler does not detect it.
#[allow(unused)]
use xpcom::interfaces::nsINestedEventLoopCondition;

const TIMEOUT: u32 = 1000;

#[derive(PartialEq, Eq)]
enum TestCase {
    Simple,
    Failure,
    Twice,
}

fn to_nsresult(res: Result<(), nsresult>) -> nsresult {
    match res {
        Ok(()) => NS_OK,
        Err(e) => e,
    }
}

#[no_mangle]
pub extern "C" fn Rust_TestTorServiceWaitUntilConnected(
    for_failure: bool,
    connected: *mut bool,
) -> nsresult {
    to_nsresult(run_test(
        if !for_failure {
            TestCase::Simple
        } else {
            TestCase::Failure
        },
        connected,
    ))
}

#[no_mangle]
pub extern "C" fn Rust_TestTorServiceWaitUntilConnectedTwice(connected: *mut bool) -> nsresult {
    to_nsresult(run_test(TestCase::Twice, connected))
}

fn run_test(case: TestCase, connected: *mut bool) -> Result<(), nsresult> {
    let server: RefPtr<nsIServerSocket> =
        create_instance(c"@mozilla.org/network/server-socket;1").ok_or(NS_ERROR_UNEXPECTED)?;
    let listener = Listener::new();
    let mut port = 0;
    unsafe {
        server.Init(-1, true, -1).to_result()?;
        server
            .AsyncListen(&*listener.coerce::<nsIServerSocketListener>())
            .to_result()?;
        server.GetPort(&mut port).to_result()?;
    }
    if port <= 0 {
        return Err(NS_ERROR_UNEXPECTED);
    }

    if case == TestCase::Failure {
        unsafe { server.Close() }.to_result()?;
    }

    let event_condition = EventCondition::new();
    let ec = event_condition.clone();
    let callback = move |is_connected| {
        if !connected.is_null() {
            unsafe {
                *connected = is_connected;
            }
        } else {
            panic!("We expected a non-null test outcome!");
        }
        ec.done.set(true);
    };
    if case != TestCase::Twice {
        test_wait_until_connected(port, TIMEOUT, callback)?;
    } else {
        test_wait_until_connected_twice(port, TIMEOUT, callback)?;
    }

    let tm = get_service::<nsIThreadManager>(c"@mozilla.org/thread-manager;1").unwrap();
    // SpinEventLoopUntil should be avoided, but in this case we need it to keep
    // the test running until we actually get callback called.
    // Worst case scenario: we hit a timeout.
    // Additional unsafety is due to the FFI call, but it is exposed to Rust, so
    // okay to call.
    unsafe {
        tm.SpinEventLoopUntil(
            &*"Testing TorService wait_until_connected".adapt(),
            event_condition.coerce(),
        )
        .to_result()?;
    }

    if !event_condition.done.get() {
        Err(NS_ERROR_NET_TIMEOUT)
    } else {
        Ok(())
    }
}

#[xpcom(implement(nsIServerSocketListener), nonatomic)]
struct Listener {}

impl Listener {
    fn new() -> RefPtr<Self> {
        Self::allocate(InitListener {})
    }

    xpcom_method!(on_socket_accepted => OnSocketAccepted(
        server: *const nsIServerSocket,
        transport: *const nsISocketTransport
    ));
    fn on_socket_accepted(
        &self,
        _: &nsIServerSocket,
        _: &nsISocketTransport,
    ) -> Result<(), nsresult> {
        Ok(())
    }

    xpcom_method!(on_stop_listening => OnStopListening(
        server: *const nsIServerSocket,
        status: nsresult
    ));
    fn on_stop_listening(&self, _: &nsIServerSocket, _: nsresult) -> Result<(), nsresult> {
        Ok(())
    }
}

#[xpcom(implement(nsINestedEventLoopCondition), nonatomic)]
struct EventCondition {
    done: Cell<bool>,
    start_time: Instant,
}

impl EventCondition {
    fn new() -> RefPtr<Self> {
        Self::allocate(InitEventCondition {
            done: Cell::new(false),
            start_time: Instant::now(),
        })
    }

    xpcom_method!(is_done => IsDone() -> bool);
    fn is_done(&self) -> Result<bool, nsresult> {
        Ok(self.done.get() || (Instant::now() - self.start_time) > Duration::new(30, 0))
    }
}
