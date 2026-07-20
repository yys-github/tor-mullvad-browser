// Licensed under the Apache License, Version 2.0,
// <http://apache.org/licenses/LICENSE-2.0> or the MIT license
// <http://opensource.org/licenses/MIT>, at your option. This file may not be
// copied, modified, or distributed except according to those terms.

use bytes::Bytes;
use std::path::{Path, PathBuf};

use super::{
    control_port::{ControlSocket, ControlSocketError},
    BootstrapStatus,
};

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum CTorFile {
    TorBinary,
    UserDataDirectory,
    Torrc,
    TorrcDefaults,
    Geoip,
    Geoip6,
    OnionAuthDir,
    PtStartupDir,
}

pub trait CTorGateway {
    fn make_tcp_socket(
        &self,
        host: &String,
        port: u16,
        timeout: u32,
        callback: Box<dyn FnOnce(Option<Box<dyn ControlSocket>>)>,
    ) -> Result<(), ControlSocketError>;
    fn make_ipc_socket(
        &self,
        path: &Path,
        timeout: u32,
        callback: Box<dyn FnOnce(Option<Box<dyn ControlSocket>>)>,
    ) -> Result<(), ControlSocketError>;
    fn get_path(&self, file: CTorFile) -> PathBuf;

    fn broadcast_log_message(&self, severity: String, message: Bytes);
    fn broadcast_bootstrap_status(&self, status: &BootstrapStatus);
    fn broadcast_bootstrap_error(&self, status: &BootstrapStatus);
}
