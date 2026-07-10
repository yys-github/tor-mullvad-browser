// Licensed under the Apache License, Version 2.0,
// <http://apache.org/licenses/LICENSE-2.0> or the MIT license
// <http://opensource.org/licenses/MIT>, at your option. This file may not be
// copied, modified, or distributed except according to those terms.

use std::io;
use thiserror::Error;

#[derive(Error, Debug, Clone, PartialEq, Eq)]
pub enum ProcessError {
    #[error("0 is an invalid value for a port")]
    InvalidPort,
    #[error("disabling authentication is not supported")]
    AuthenticationRequired,
    #[error("the password cannot be empty")]
    EmptyPassword,
    #[error("transparent proxies are not supported")]
    TransparentProxyUnsupported,
    #[error("I/O error: {1}")]
    IoError(io::ErrorKind, String),
}

impl From<io::Error> for ProcessError {
    fn from(e: io::Error) -> Self {
        Self::IoError(e.kind(), e.to_string())
    }
}
