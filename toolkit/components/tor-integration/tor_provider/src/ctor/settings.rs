// Licensed under the Apache License, Version 2.0,
// <http://apache.org/licenses/LICENSE-2.0> or the MIT license
// <http://opensource.org/licenses/MIT>, at your option. This file may not be
// copied, modified, or distributed except according to those terms.

use std::path::PathBuf;

#[derive(Debug, Clone)]
pub enum ControlPortAuth {
    Password(Vec<u8>),
    Cookie(PathBuf),
    NoAuth,
}

#[derive(Debug, Clone)]
pub enum ControlPortAddress {
    TCP(String, u16),
    IPC(PathBuf),
}

#[derive(Debug, Clone)]
pub enum SocksSettings {
    TCP(String, u16),
    IPC(PathBuf),
    Auto,
    TransparentProxy,
}
