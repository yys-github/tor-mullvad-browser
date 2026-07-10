// Licensed under the Apache License, Version 2.0,
// <http://apache.org/licenses/LICENSE-2.0> or the MIT license
// <http://opensource.org/licenses/MIT>, at your option. This file may not be
// copied, modified, or distributed except according to those terms.

mod builder;
mod error;
mod password;

pub(crate) use builder::ProcessBuilder;
pub(crate) use error::ProcessError;
use password::hash_password;
