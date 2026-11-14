/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

use moz_task::dispatch_local;
use nserror::nsresult;
use nserror::{NS_ERROR_NOT_IMPLEMENTED, NS_OK};
use nsstring::{nsACString, nsCString};
use std::cell::RefCell;
use thin_vec::ThinVec;
use xpcom::interfaces::{
    nsIRunnable, torITorProxySettings, torITorReplyCallback,
};
use xpcom::RefPtr;

// Actually used, but the compiler does not detect it.
#[allow(unused)]
use xpcom::interfaces::torITorProvider;

fn dispatch_empty_response(
    name: &'static str,
    callback: *const torITorReplyCallback,
) -> Result<(), nsresult> {
    // Safety: new_from_raw handles the null case internally and return None in
    // that case. Also, it increases the reference count, which is what we need,
    // since we are storing that reference for later call.
    let maybe_callback = unsafe { RefPtr::from_raw(callback) };
    if let Some(callback) = maybe_callback {
        dispatch_local(name, move || {
            // Safety: method from our own interface that we created so that it
            // was exposed to Rust.
            unsafe { callback.OnReply(&*nsCString::new()) };
        })
    } else {
        Ok(())
    }
}

#[xpcom(implement(torITorProvider), atomic)]
pub struct ArtiProviderXpcom {
    close_handler: RefCell<Option<RefPtr<nsIRunnable>>>,
}

impl ArtiProviderXpcom {
    pub fn new() -> RefPtr<Self> {
        Self::allocate(InitArtiProviderXpcom {
            close_handler: RefCell::new(None),
        })
    }

    xpcom_method!(close => Close());
    fn close(&self) -> Result<(), nsresult> {
        // Take it first, so that we are re-enter safe.
        let close_handler = self.close_handler.borrow_mut().take();
        if let Some(ch) = close_handler {
            // Safety: call to an XPCOM method available to Rust bindings.
            unsafe { ch.Run() };
        }
        Ok(())
    }

    xpcom_method!(set_close_handler => SetCloseHandler(callback: *const nsIRunnable));
    fn set_close_handler(&self, callback: &nsIRunnable) -> Result<(), nsresult> {
        *self.close_handler.borrow_mut() = Some(RefPtr::new(callback));
        Ok(())
    }

    xpcom_method!(write_bridge_settings => WriteBridgeSettings(
        lines: *const ThinVec<nsCString>, callback: *const torITorReplyCallback));
    fn write_bridge_settings(
        &self,
        _lines: &ThinVec<nsCString>,
        callback: *const torITorReplyCallback,
    ) -> Result<(), nsresult> {
        // Pretend we were successful as this is needed to complete the
        // initialization.
        // We will have to fill the bridges.bridges list.
        // TODO: The config sample uses $ for the bridge fingerprint.
        // C-tor does not require it, we need to check if arti works also
        // without it.
        dispatch_empty_response("write_bridge_settings handler", callback)
    }

    xpcom_method!(write_proxy_settings => WriteProxySettings(
        settings: *const torITorProxySettings, callback: *const torITorReplyCallback));
    fn write_proxy_settings(
        &self,
        _settings: &torITorProxySettings,
        callback: *const torITorReplyCallback,
    ) -> Result<(), nsresult> {
        // Pretend we were successful as this is needed to complete the
        // initialization.
        // We will have to fill channel.outbound_proxy, which is a proxy URI.
        dispatch_empty_response("write_proxy_settings handler", callback)
    }

    xpcom_method!(write_firewall_settings => WriteFirewallSettings(
        ports: *const ThinVec<u16>, callback: *const torITorReplyCallback));
    fn write_firewall_settings(
        &self,
        _ports: &ThinVec<u16>,
        callback: *const torITorReplyCallback,
    ) -> Result<(), nsresult> {
        // Pretend we were successful as this is needed to complete the
        // initialization.
        // We will have to fill path_rules.reachable_addrs, which works in the
        // same way as C-tor's ReachableAddresses.
        dispatch_empty_response("write_firewall_settings handler", callback)
    }

    xpcom_method!(flush_settings => FlushSettings(callback: *const torITorReplyCallback));
    fn flush_settings(&self, callback: *const torITorReplyCallback) -> Result<(), nsresult> {
        // Arti does not have an equivalent as far as I know.
        dispatch_empty_response("flush_settings handler", callback)
    }

    xpcom_method!(connect => Connect(callback: *const torITorReplyCallback));
    fn connect(&self, _callback: *const torITorReplyCallback) -> Result<(), nsresult> {
        Err(NS_ERROR_NOT_IMPLEMENTED)
    }

    xpcom_method!(stop_bootstrap => StopBootstrap(callback: *const torITorReplyCallback));
    fn stop_bootstrap(&self, _callback: *const torITorReplyCallback) -> Result<(), nsresult> {
        Err(NS_ERROR_NOT_IMPLEMENTED)
    }

    xpcom_method!(newnym => Newnym(callback: *const torITorReplyCallback));
    fn newnym(&self, callback: *const torITorReplyCallback) -> Result<(), nsresult> {
        // Arti does not have an equivalent as far as I know.
        dispatch_empty_response("newnym handler", callback)
    }

    xpcom_method!(get_pluggable_transports => GetPluggableTransports(
        callback: *const torITorReplyCallback));
    fn get_pluggable_transports(
        &self,
        _callback: *const torITorReplyCallback,
    ) -> Result<(), nsresult> {
        Err(NS_ERROR_NOT_IMPLEMENTED)
    }

    xpcom_method!(onion_auth_add => OnionAuthAdd(
        address: *const nsACString,
        b64_private_key: *const nsACString,
        is_permanent: bool,
        callback: *const torITorReplyCallback));
    fn onion_auth_add(
        &self,
        _address: &nsACString,
        _b64_private_key: &nsACString,
        _is_permanent: bool,
        _callback: *const torITorReplyCallback,
    ) -> Result<(), nsresult> {
        Err(NS_ERROR_NOT_IMPLEMENTED)
    }

    xpcom_method!(onion_auth_remove => OnionAuthRemove(
        address: *const nsACString, callback: *const torITorReplyCallback));
    fn onion_auth_remove(
        &self,
        _address: &nsACString,
        _callback: *const torITorReplyCallback,
    ) -> Result<(), nsresult> {
        Err(NS_ERROR_NOT_IMPLEMENTED)
    }

    xpcom_method!(onion_auth_view_keys => OnionAuthViewKeys(callback: *const torITorReplyCallback));
    fn onion_auth_view_keys(&self, _callback: *const torITorReplyCallback) -> Result<(), nsresult> {
        Err(NS_ERROR_NOT_IMPLEMENTED)
    }

    xpcom_method!(get_current_bridge => GetCurrentBridge() -> nsACString);
    fn get_current_bridge(&self) -> Result<nsCString, nsresult> {
        Err(NS_ERROR_NOT_IMPLEMENTED)
    }
}
