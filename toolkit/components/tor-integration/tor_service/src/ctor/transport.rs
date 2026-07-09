/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

use moz_task::get_current_thread;
use nserror::nsresult;
use nserror::{
    NS_ERROR_NET_TIMEOUT, NS_ERROR_NOT_AVAILABLE, NS_ERROR_OUT_OF_MEMORY, NS_ERROR_UNEXPECTED,
    NS_NET_STATUS_CONNECTED_TO, NS_OK,
};
use nsstring::nsACString;
use std::{cell::RefCell, ptr::null};
use thin_vec::ThinVec;
use xpcom::interfaces::{
    nsIAsyncInputStream, nsIAsyncOutputStream, nsIFile, nsISocketTransport,
    nsISocketTransportService, nsITimer, nsITimerCallback, nsITransport,
};
use xpcom::{get_service, getter_addrefs, RefPtr, XpCom};

// Actually used, but the compiler does not detect it.
#[allow(unused)]
use xpcom::interfaces::nsITransportEventSink;

// To be able to wait to be connected, the transport alone is not enough, we
// need to attach the streams to it.
pub struct Transport {
    pub transport: RefPtr<nsISocketTransport>,
    pub input_stream: RefPtr<nsIAsyncInputStream>,
    pub output_stream: RefPtr<nsIAsyncOutputStream>,
}

impl Transport {
    /// Setup a builder for a TCP socket.
    pub(super) fn tcp(host: &nsACString, port: i32) -> Result<Self, nsresult> {
        // Empty array: default socket type (TCP).
        // There is no way to be explicit about TCP.
        let types = ThinVec::new();
        // Safety: call to an XPCOM method available to Rust bindings.
        Self::new(|sts, t| unsafe { sts.CreateTransport(&types, host, port, null(), null(), t) })
    }

    /// Setup a builder for a Unix-domain socket.
    pub(super) fn ipc(socket: &nsIFile) -> Result<Self, nsresult> {
        // Safety: call to an XPCOM method available to Rust bindings.
        Self::new(|sts, t| unsafe { sts.CreateUnixDomainTransport(socket, t) })
    }

    fn new<F: FnOnce(&nsISocketTransportService, *mut *const nsISocketTransport) -> nsresult>(
        f: F,
    ) -> Result<Self, nsresult> {
        let sts = get_service::<nsISocketTransportService>(
            c"@mozilla.org/network/socket-transport-service;1",
        )
        .ok_or(NS_ERROR_NOT_AVAILABLE)?;
        // Safety: call to an XPCOM method available to Rust bindings.
        let transport = getter_addrefs(|t| f(&sts, t))?;

        // Safety: call to an XPCOM method available to Rust bindings.
        // Notice that when in non-blocking mode, streams must support async
        // interfaces (as per nsITransport's documentation).
        let input_stream = getter_addrefs(|p| unsafe {
            transport.OpenInputStream(nsITransport::OPEN_UNBUFFERED, 0, 0, p)
        })?
        .query_interface::<nsIAsyncInputStream>()
        .ok_or(NS_ERROR_UNEXPECTED)?;

        // Safety: call to an XPCOM method available to Rust bindings.
        let output_stream = getter_addrefs(|p| unsafe {
            transport.OpenOutputStream(nsITransport::OPEN_UNBUFFERED, 0, 0, p)
        })?
        .query_interface::<nsIAsyncOutputStream>()
        .ok_or(NS_ERROR_UNEXPECTED)?;

        Ok(Self {
            transport,
            input_stream,
            output_stream,
        })
    }

    pub(super) fn wait_until_connected(
        self,
        timeout: u32,
        callback: Box<dyn FnOnce(Option<Transport>)>,
    ) -> Result<(), nsresult> {
        TransportStatusSink::wait_until_connected(
            self.transport.clone(),
            timeout,
            Box::new(move |connected| {
                if connected {
                    callback(Some(self));
                } else {
                    // Safety: call to XPCOM methods available to Rust bindings.
                    unsafe {
                        // We ignore any errors here, as we are going to drop
                        // all of them anyway.
                        let _ = self.input_stream.Close();
                        let _ = self.output_stream.Close();
                        let _ = self.transport.Close(NS_ERROR_NET_TIMEOUT);
                    }
                    callback(None);
                }
            }),
        )
    }
}

#[xpcom(implement(nsITransportEventSink, nsITimerCallback), nonatomic)]
struct TransportStatusSink {
    transport: RefPtr<nsISocketTransport>,
    timer: RefPtr<nsITimer>,
    on_connected: RefCell<Option<Box<dyn FnOnce(bool)>>>,
}

impl TransportStatusSink {
    /// Replace the event sink of the passed transport, and wait to receive a
    /// NS_NET_STATUS_CONNECTED_TO event. At that point, the callback is called
    /// with a true value.
    /// If this does not happen within the passed timeout, the callback is still
    /// called, but with a false value.
    ///
    /// Replacing the sink again might lead to false negatives, as the support
    /// object is not notified of the change, and it cannot cancel the timer.
    /// At least, this allows us to give the guarantee that the callback will
    /// always be called, except when this function returns an Err.
    fn wait_until_connected(
        transport: RefPtr<nsISocketTransport>,
        timeout: u32,
        callback: Box<dyn FnOnce(bool)>,
    ) -> Result<(), nsresult> {
        let timer = xpcom::create_instance::<nsITimer>(c"@mozilla.org/timer;1")
            // The error might be a different, but create_instance hides it, so
            // return a generic out of memory.
            .ok_or(NS_ERROR_OUT_OF_MEMORY)?;
        let s = Self::allocate(InitTransportStatusSink {
            transport,
            timer,
            on_connected: RefCell::new(None),
        });

        s.setup_sink()?;
        s.init_timer(timeout)?;

        // Wait until we are sure initialization went through to set the
        // callback, otherwise our drop might call the callback also in case of
        // initialization errors.
        *s.on_connected.borrow_mut() = Some(callback);
        s.check_alive();
        Ok(())
    }

    fn setup_sink(&self) -> Result<(), nsresult> {
        let target = get_current_thread()?;
        // Safety: we call an FFI method available to Rust bindings.
        // We pass raw pointers, but they are to reference counted objects, and
        // we rely on the function to increase the ref count when needed.
        unsafe {
            self.transport
                .SetEventSink(&*self.coerce(), &*target.coerce())
        }
        .to_result()
    }

    fn init_timer(&self, timeout: u32) -> Result<(), nsresult> {
        // Safety: we call an FFI method available to Rust bindings.
        // We pass ourselves as a raw pointer, but the method is expected to
        // increase our ref count.
        unsafe {
            self.timer.InitWithCallback(
                &*RefPtr::new(self).coerce(),
                timeout,
                nsITimer::TYPE_ONE_SHOT as u32,
            )
        }
        .to_result()
    }

    fn check_alive(&self) -> bool {
        let mut alive = false;
        // Safety: we call an FFI method available to Rust bindings.
        // The pointer is valid, as it is from our stack, and the function will
        // not store it.
        // We do not check the returned value because IsAlive cannot fail.
        let _ = unsafe { self.transport.IsAlive(&mut alive) };
        if alive {
            self.maybe_call(true);
        }
        alive
    }

    xpcom_method!(on_transport_status => OnTransportStatus(
        transport: *const nsITransport,
        status: nsresult,
        progress: i64,
        progress_max: i64
    ));
    fn on_transport_status(
        &self,
        transport: &nsITransport,
        status: nsresult,
        _progress: i64,
        _progress_max: i64,
    ) -> Result<(), nsresult> {
        // This interface does not allow us to catch errors such as a failed
        // resolution. However, a timeout due to tor not responding will be the
        // case in which we expect to fail the most.

        if status == NS_NET_STATUS_CONNECTED_TO {
            // We take for granted that from now on, the IsAlive call will
            // always return true.
            self.maybe_call(true);
        }
        Ok(())
    }

    xpcom_method!(notify => Notify(timer: *const nsITimer));
    fn notify(&self, _timer: &nsITimer) -> Result<(), nsresult> {
        if !self.check_alive() {
            self.maybe_call(false);
        }
        Ok(())
    }

    fn maybe_call(&self, connected: bool) {
        // Safety: we call an FFI method available to Rust bindings.
        // Passing both null pointers is allowed to remove the event sink.
        let rv = unsafe { self.transport.SetEventSink(null(), null()) };
        if rv.failed() {
            log::warn!("Failed to remove the transport event sink: {}", rv);
        }

        // Safety: we call an FFI method available to Rust bindings.
        // At the moment, canceling cannot fail, but in any case, we cannot do
        // anything about cancel failures, so just warn.
        let rv = unsafe { self.timer.Cancel() };
        if rv.failed() {
            log::warn!("Failed to cancel the timer: {}", rv);
        }

        let on_connected = self.on_connected.borrow_mut().take();
        if let Some(f) = on_connected {
            (f)(connected);
        }
    }
}

impl Drop for TransportStatusSink {
    fn drop(&mut self) {
        // Notice: we expect this to never actually call the callback, as the
        // timer should have a strong reference to us.
        // Therefore, if the timer ends, we should consume the callback before
        // reaching drop.
        self.maybe_call(false);
    }
}

#[cfg(feature = "gtest")]
pub mod gtest {
    use super::*;

    use nsstring::nsCStringLike;

    pub fn test_wait_until_connected<F>(
        port: i32,
        timeout: u32,
        callback: F,
    ) -> Result<(), nsresult>
    where
        F: FnOnce(bool) + 'static,
    {
        let t = Transport::tcp(&"127.0.0.1".adapt(), port)?;
        t.wait_until_connected(
            timeout,
            Box::new(move |conn| {
                callback(conn.is_some());
            }),
        )
    }

    pub fn test_wait_until_connected_twice<F>(
        port: i32,
        timeout: u32,
        callback: F,
    ) -> Result<(), nsresult>
    where
        F: FnOnce(bool) + 'static,
    {
        let t = Transport::tcp(&"127.0.0.1".adapt(), port)?;
        t.wait_until_connected(
            timeout,
            Box::new(move |conn| {
                if let Some(c) = conn {
                    c.wait_until_connected(
                        timeout,
                        Box::new(|conn| {
                            callback(conn.is_some());
                        }),
                    )
                    // Ideally, we would like to send the error back with the
                    // callback. However, we move it to the connected callback,
                    // and refactoring everything to avoid this would increase
                    // the complexity.
                    .unwrap()
                } else {
                    callback(false);
                }
            }),
        )
    }
}
