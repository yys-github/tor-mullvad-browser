/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

use nserror::nsresult;
use xpcom::interfaces::{torITorProvider, torITorProviderInitializationCallback};

use super::xpcom_wrapper::ArtiProviderXpcom;

pub fn create_arti_provider(
    callback: &torITorProviderInitializationCallback,
) -> Result<(), nsresult> {
    let provider = ArtiProviderXpcom::new();
    // Safety: method from our own interface that we created so that it was
    // exposed to Rust.
    // We lend the providerreference to the callback and we expect it to
    // increase the reference count (which is the XPCOM convention).
    unsafe { callback.OnSuccess(&*provider.coerce::<torITorProvider>()) }.to_result()
}
