/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

mod control_port;
mod control_socket;
mod transport;

pub(crate) use control_port::ControlPortXpcom;

#[cfg(feature = "gtest")]
pub mod gtest {
    pub use super::transport::gtest::*;
}
