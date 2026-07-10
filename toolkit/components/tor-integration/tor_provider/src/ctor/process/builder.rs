// Licensed under the Apache License, Version 2.0,
// <http://apache.org/licenses/LICENSE-2.0> or the MIT license
// <http://opensource.org/licenses/MIT>, at your option. This file may not be
// copied, modified, or distributed except according to those terms.

use std::{
    env,
    fs::{self, DirBuilder},
    io,
    net::Ipv6Addr,
    path::{Path, PathBuf},
    process::{id as get_pid, Child, Command, ExitStatus, Stdio},
};

#[cfg(unix)]
use std::os::unix::fs::{DirBuilderExt, OpenOptionsExt};

use super::{hash_password, ProcessError};
use crate::ctor::{controller::tor_escape_into, settings::*};

pub(crate) struct TorProcess {
    process: Child,
}

impl TorProcess {
    pub fn wait(&mut self) -> io::Result<ExitStatus> {
        self.process.wait()
    }
}

pub(crate) struct ProcessBuilder {
    tor: PathBuf,
    data_dir: PathBuf,
    onion_auth_dir: PathBuf,
    cwd: Option<PathBuf>,
    torrc_path: Option<PathBuf>,
    torrc_defaults_path: Option<PathBuf>,
    geoip_path: Option<PathBuf>,
    geoip6_path: Option<PathBuf>,
    control_port_address: ControlPortAddress,
    control_port_auth: ControlPortAuth,
    socks_settings: SocksSettings,
    socks_flags: String,
}

impl ProcessBuilder {
    pub fn new<T: AsRef<Path>, D: AsRef<Path>, O: AsRef<Path>>(
        tor_binary: T,
        data_dir: D,
        onion_auth_dir: O,
    ) -> Self {
        ProcessBuilder {
            tor: tor_binary.as_ref().into(),
            data_dir: data_dir.as_ref().into(),
            onion_auth_dir: onion_auth_dir.as_ref().into(),
            cwd: None,
            torrc_path: None,
            torrc_defaults_path: None,
            geoip_path: None,
            geoip6_path: None,
            control_port_address: ControlPortAddress::TCP(String::from("127.0.0.1"), 9151),
            control_port_auth: ControlPortAuth::NoAuth,
            socks_settings: SocksSettings::TCP(String::from("127.0.0.1"), 9150),
            socks_flags: String::new(),
        }
    }

    pub fn working_directory<P: AsRef<Path>>(&mut self, working_directory: P) -> &mut Self {
        self.cwd = Some(working_directory.as_ref().into());
        self
    }

    pub fn torrc<P: AsRef<Path>>(&mut self, torrc: P) -> &mut Self {
        self.torrc_path = Some(torrc.as_ref().into());
        self
    }

    pub fn torrc_defaults<P: AsRef<Path>>(&mut self, torrc_defaults: P) -> &mut Self {
        self.torrc_defaults_path = Some(torrc_defaults.as_ref().into());
        self
    }

    pub fn geoip<P: AsRef<Path>>(&mut self, geoip: P) -> &mut Self {
        self.geoip_path = Some(geoip.as_ref().into());
        self
    }

    pub fn geoip6<P: AsRef<Path>>(&mut self, geoip6: P) -> &mut Self {
        self.geoip6_path = Some(geoip6.as_ref().into());
        self
    }

    pub fn control_port(&mut self, address: ControlPortAddress) -> &mut Self {
        self.control_port_address = address;
        self
    }

    pub fn control_auth(&mut self, settings: ControlPortAuth) -> &mut Self {
        self.control_port_auth = settings;
        self
    }

    pub fn socks_port(&mut self, settings: SocksSettings) -> &mut Self {
        self.socks_settings = settings;
        self
    }

    pub fn socks_port_flags(&mut self, flags: String) -> &mut Self {
        self.socks_flags = flags;
        self
    }

    /// Start the process.
    /// Notice: this function performs I/O, so the caller might want to run it
    /// on a separate thread.
    pub fn build(self) -> Result<TorProcess, ProcessError> {
        let mut cmd = self.build_command()?;
        let process = cmd.spawn()?;
        Ok(TorProcess { process })
    }

    fn build_command(&self) -> Result<Command, ProcessError> {
        let tor_real = fs::canonicalize(&self.tor)?;
        let mut cmd = Command::new(&tor_real);
        if let Some(cwd) = &self.cwd {
            cmd.current_dir(cwd);
        }

        // tor requires torrc to exist if passed, or it will exit with an error.
        if let Some(torrc) = &self.torrc_path {
            let mut opener = fs::OpenOptions::new();
            opener.write(true).truncate(false).create(true);
            {
                #[cfg(unix)]
                opener.mode(0o600);
            }
            if let Err(e) = opener.open(torrc) {
                return Err(ProcessError::IoError(e.kind(), e.to_string()));
            }
        }

        self.maybe_add_file("-f", &self.torrc_path, &mut cmd);
        self.maybe_add_file("--defaults-torrc", &self.torrc_defaults_path, &mut cmd);
        self.add_directory("DataDirectory", &self.data_dir, &mut cmd)?;
        self.add_directory("ClientOnionAuthDir", &self.onion_auth_dir, &mut cmd)?;
        self.maybe_add_file("GeoIPFile", &self.geoip_path, &mut cmd);
        self.maybe_add_file("GeoIPv6File", &self.geoip6_path, &mut cmd);
        self.add_control_port(&mut cmd)?;
        self.add_socks_port(&mut cmd)?;

        let mut buf = itoa::Buffer::new();
        cmd.args(&["__OwningControllerProcess", buf.format(get_pid())]);

        // On the JS implementation, this will be skipped if the environment
        // variable TOR_FORCE_NET_CONFIG is set to 0.
        // As a matter of fact, the TorConnect state machine will also pass a
        // DisableNetwork, so unless quickconnect is also enabled, the result is
        // that the bootstrap is started and then immediately canceled.
        // Notice that we already deprecated this variable a long time ago.
        // https://gitlab.torproject.org/tpo/applications/wiki/-/wikis/Environment-variables-and-related-preferences#tor_force_net_config
        cmd.args(&["DisableNetwork", "1"]);

        if let Some(tor_directory) = tor_real.parent() {
            self.ld_library_path(tor_directory, &mut cmd);
        }
        cmd.stdin(Stdio::null());

        Ok(cmd)
    }

    fn maybe_add_file(&self, key: &str, file: &Option<PathBuf>, cmd: &mut Command) {
        if let Some(path) = file {
            cmd.arg(key).arg(path);
        }
    }

    fn add_directory(&self, key: &str, dir: &Path, cmd: &mut Command) -> io::Result<()> {
        let mut builder = DirBuilder::new();
        builder.recursive(true);
        {
            #[cfg(unix)]
            builder.mode(0o700);
        }
        builder.create(dir)?;
        cmd.arg(key).arg(dir);
        Ok(())
    }

    fn add_control_port(&self, cmd: &mut Command) -> Result<(), ProcessError> {
        let control_addr = match &self.control_port_address {
            ControlPortAddress::IPC(path) => format_ipc(path),
            ControlPortAddress::TCP(host, port) => format_tcp(host, *port)?,
        };
        cmd.arg("+__ControlPort").arg(control_addr);

        match &self.control_port_auth {
            ControlPortAuth::Password(pass) => {
                if pass.is_empty() {
                    return Err(ProcessError::EmptyPassword);
                }
                // Notice: this is going to be visible in /proc or other ways
                // to check the arguments passed to a process.
                // This is coherent with the legacy behavior, but it is not
                // optimal.
                cmd.arg("HashedControlPassword").arg(hash_password(pass));
            }
            ControlPortAuth::Cookie(path) => {
                cmd.arg("CookieAuthentication").arg("1");
                cmd.arg("CookieAuthFile").arg(path);
            }
            ControlPortAuth::NoAuth => {
                return Err(ProcessError::AuthenticationRequired);
            }
        };
        Ok(())
    }

    fn add_socks_port(&self, cmd: &mut Command) -> Result<(), ProcessError> {
        let mut socks_arg = match &self.socks_settings {
            SocksSettings::IPC(path) => format_ipc(path),
            SocksSettings::TCP(host, port) => format_tcp(host, *port)?,
            SocksSettings::Auto => String::from("auto"),
            SocksSettings::TransparentProxy => {
                return Err(ProcessError::TransparentProxyUnsupported);
            }
        };
        if !self.socks_flags.is_empty() {
            socks_arg.push(' ');
            socks_arg.push_str(&self.socks_flags);
        }
        cmd.arg("+__SocksPort").arg(socks_arg);
        Ok(())
    }

    #[cfg(all(not(target_os = "windows"), not(target_os = "macos")))]
    fn ld_library_path(&self, tor_dir: &Path, cmd: &mut Command) {
        let mut val = tor_dir.as_os_str().to_os_string();
        match env::var_os("LD_LIBRARY_PATH") {
            Some(v) if !v.is_empty() => {
                val.push(":");
                val.push(v);
            }
            _ => {}
        }
        cmd.env("LD_LIBRARY_PATH", val);
    }

    #[cfg(any(target_os = "windows", target_os = "macos"))]
    fn ld_library_path(&self, _tor_dir: &Path, _cmd: &mut Command) {
        // Not needed on Windows/macOS.
    }
}

fn format_ipc(path: &Path) -> String {
    let mut arg = String::from("unix:");
    tor_escape_into(path.as_os_str().as_encoded_bytes(), &mut arg);
    arg
}

fn format_tcp(host: &str, port: u16) -> Result<String, ProcessError> {
    if port == 0 {
        Err(ProcessError::InvalidPort)
    } else if !host.is_empty() {
        if let Ok(ipv6) = host.parse::<Ipv6Addr>() {
            // tor-browser#45461: make sure IPv6 addresses always have brackets.
            Ok(format!("[{}]:{}", ipv6, port))
        } else {
            Ok(format!("{}:{}", host, port))
        }
    } else {
        Ok(port.to_string())
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::ffi::OsStr;
    use tempfile::TempDir;

    fn make_builder(tmpdir: &Path, add_auth: bool) -> ProcessBuilder {
        let tor = tmpdir.join("tor");
        fs::write(&tor, b"").expect("Could not create the placeholder tor binary");
        let mut b = ProcessBuilder::new(tor, tmpdir.join("data"), tmpdir.join("onion-auth"));
        if add_auth {
            b.control_auth(ControlPortAuth::Password(vec![1, 2, 3, 4]));
        }
        b
    }

    fn get_arg_value<'a>(cmd: &'a Command, key: &str) -> Option<&'a OsStr> {
        let mut iter = cmd.get_args().peekable();
        while let Some(item) = iter.next() {
            if item == key {
                return iter.next();
            }
        }
        None
    }

    #[test]
    fn authentication_is_compulsory() {
        let dir = TempDir::with_prefix("no-auth").unwrap();
        let b = make_builder(dir.path(), false);
        assert_eq!(
            b.build_command().unwrap_err(),
            ProcessError::AuthenticationRequired
        );
    }

    #[test]
    fn empty_password() {
        let dir = TempDir::with_prefix("empty-password").unwrap();
        let mut b = make_builder(dir.path(), false);
        b.control_auth(ControlPortAuth::Password(Vec::new()));
        assert_eq!(b.build_command().unwrap_err(), ProcessError::EmptyPassword);
    }

    #[test]
    fn password_is_hashed() {
        let dir = TempDir::with_prefix("hashed-password").unwrap();
        let mut b = make_builder(dir.path(), false);
        let password = "t3stP4ssw0rd!";
        b.control_auth(ControlPortAuth::Password(password.as_bytes().into()));
        let cmd = b.build_command().unwrap();
        let hashed_pass = get_arg_value(&cmd, "HashedControlPassword").unwrap();
        // The password has a random seed, so we cannot predict the exact value
        // we get for this parameter. We can only check it looks like a hash as
        // requested by tor (it starts with 16: and then we check its length).
        assert!(hashed_pass.as_encoded_bytes().starts_with(b"16:"));
        // "16:" + 8-byte hash as hex + "60" + hex digest of sha1 (20 bytes)
        const PASS_LENTH: usize = 3 + 16 + 2 + 40;
        assert_eq!(hashed_pass.len(), PASS_LENTH);
        assert!(!cmd
            .get_args()
            .any(|a| a.to_string_lossy().contains(password)));
        assert!(get_arg_value(&cmd, "CookieAuthentication").is_none());
        assert!(get_arg_value(&cmd, "CookieAuthFile").is_none());
    }

    #[test]
    fn cookie_auth() {
        let dir = TempDir::with_prefix("cookie-auth").unwrap();
        let mut b = make_builder(dir.path(), false);
        let cookie = dir.path().join("control-cookie");
        b.control_auth(ControlPortAuth::Cookie(cookie.clone()));
        let cmd = b.build_command().unwrap();
        assert_eq!(get_arg_value(&cmd, "CookieAuthentication").unwrap(), "1");
        assert_eq!(get_arg_value(&cmd, "CookieAuthFile").unwrap(), cookie);
        assert!(get_arg_value(&cmd, "HashedControlPassword").is_none());
    }

    #[test]
    fn working_dir() {
        let dir = TempDir::with_prefix("working-dir").unwrap();
        let wd = dir.path().join("wd");
        let mut b = make_builder(dir.path(), true);
        b.working_directory(&wd);
        let cmd = b.build_command().unwrap();
        assert_eq!(cmd.get_current_dir().unwrap(), wd);
    }

    #[test]
    fn control_tcp() {
        let dir = TempDir::with_prefix("control-tcp").unwrap();
        let mut b = make_builder(dir.path(), true);
        b.control_port(ControlPortAddress::TCP(String::from("192.168.1.4"), 9251));
        let cmd = b.build_command().unwrap();
        assert_eq!(
            get_arg_value(&cmd, "+__ControlPort").unwrap(),
            "192.168.1.4:9251"
        );
    }

    #[test]
    fn control_ipc() {
        let dir = TempDir::with_prefix("control-ipc").unwrap();
        let ipc_path = dir.path().join("control-port");
        let mut b = make_builder(dir.path(), true);
        b.control_port(ControlPortAddress::IPC(ipc_path.clone()));
        let cmd = b.build_command().unwrap();
        assert_eq!(
            get_arg_value(&cmd, "+__ControlPort").unwrap(),
            format_ipc(&ipc_path).as_str()
        );
    }

    #[test]
    fn socks_tcp() {
        let dir = TempDir::with_prefix("socks-tcp").unwrap();
        let mut b = make_builder(dir.path(), true);
        b.socks_port(SocksSettings::TCP(String::from("192.168.1.4"), 9250));
        let cmd = b.build_command().unwrap();
        assert_eq!(
            get_arg_value(&cmd, "+__SocksPort").unwrap(),
            "192.168.1.4:9250"
        );
    }

    #[test]
    fn socks_ipc() {
        let dir = TempDir::with_prefix("socks-ipc").unwrap();
        let ipc_path = dir.path().join("socks-port");
        let mut b = make_builder(dir.path(), true);
        b.socks_port(SocksSettings::IPC(ipc_path.clone()));
        let cmd = b.build_command().unwrap();
        assert_eq!(
            get_arg_value(&cmd, "+__SocksPort").unwrap(),
            format_ipc(&ipc_path).as_str()
        );
    }

    #[test]
    fn socks_auto() {
        let dir = TempDir::with_prefix("socks-auto").unwrap();
        let mut b = make_builder(dir.path(), true);
        b.socks_port(SocksSettings::Auto);
        let cmd = b.build_command().unwrap();
        assert_eq!(get_arg_value(&cmd, "+__SocksPort").unwrap(), "auto");
    }

    #[test]
    fn transparent_proxy() {
        let dir = TempDir::with_prefix("transparent").unwrap();
        let mut b = make_builder(dir.path(), true);
        b.socks_port(SocksSettings::TransparentProxy);
        assert!(matches!(
            b.build_command(),
            Err(ProcessError::TransparentProxyUnsupported)
        ));
    }

    #[test]
    fn socks_flag() {
        let dir = TempDir::with_prefix("socks-flags").unwrap();
        let mut b = make_builder(dir.path(), true);
        let flags = "ExtendedErrors IPv6Traffic PreferIPv6 KeepAliveIsolateSOCKSAuth";
        b.socks_port_flags(flags.into());
        let cmd = b.build_command().unwrap();
        assert_eq!(
            get_arg_value(&cmd, "+__SocksPort").unwrap(),
            format!("127.0.0.1:9150 {}", flags).as_str(),
        );
    }

    #[test]
    fn always_have_ports() {
        let dir = TempDir::with_prefix("control-port").unwrap();
        let b = make_builder(dir.path(), true);
        let cmd = b.build_command().unwrap();
        assert!(get_arg_value(&cmd, "+__ControlPort").is_some());
        assert!(get_arg_value(&cmd, "+__SocksPort").is_some());
    }

    #[test]
    fn create_directories_and_torrc() {
        let dir = TempDir::with_prefix("create-dirs").unwrap();
        let torrc = dir.path().join("torrc");
        let mut b = make_builder(dir.path(), true);
        b.torrc(&torrc);
        let cmd = b.build_command().unwrap();
        assert!(dir.path().join("data").is_dir());
        assert!(dir.path().join("onion-auth").is_dir());
        assert!(torrc.is_file());
        assert_eq!(
            get_arg_value(&cmd, "DataDirectory").unwrap(),
            dir.path().join("data")
        );
        assert_eq!(get_arg_value(&cmd, "-f").unwrap(), torrc.as_os_str());
    }

    #[test]
    fn existing_directories() {
        let dir = TempDir::with_prefix("existing-dirs").unwrap();
        fs::create_dir_all(dir.path().join("data")).unwrap();
        fs::create_dir_all(dir.path().join("onion-auth")).unwrap();
        let torrc = dir.path().join("torrc");
        fs::write(&torrc, "").unwrap();
        let mut b = make_builder(dir.path(), true);
        b.torrc(&torrc);
        let _ = b.build_command().unwrap();
    }

    #[test]
    fn support_files() {
        let dir = TempDir::with_prefix("support_files").unwrap();
        let defaults = dir.path().join("torrc-defaults");
        let geoip4 = dir.path().join("geoip");
        let geoip6 = dir.path().join("geoip6");
        let mut b = make_builder(dir.path(), true);
        b.torrc_defaults(&defaults);
        b.geoip(&geoip4);
        b.geoip6(&geoip6);
        let cmd = b.build_command().unwrap();
        assert_eq!(get_arg_value(&cmd, "--defaults-torrc").unwrap(), defaults);
        assert_eq!(get_arg_value(&cmd, "GeoIPFile").unwrap(), geoip4);
        assert_eq!(get_arg_value(&cmd, "GeoIPv6File").unwrap(), geoip6);
        // tor might fail, but tehse files might be in a RO-directory, so we
        // must not try to create them.
        assert!(!defaults.exists());
        assert!(!geoip4.exists());
        assert!(!geoip6.exists());
    }

    #[test]
    fn no_default_files() {
        let dir = TempDir::with_prefix("default-files").unwrap();
        let b = make_builder(dir.path(), true);
        let cmd = b.build_command().unwrap();
        assert!(get_arg_value(&cmd, "-f").is_none());
        assert!(get_arg_value(&cmd, "--defaults-torrc").is_none());
        assert!(get_arg_value(&cmd, "GeoIPFile").is_none());
        assert!(get_arg_value(&cmd, "GeoIPv6File").is_none());
    }

    #[test]
    fn always_disables_network_and_owning_process() {
        let dir = TempDir::with_prefix("fixed-args").unwrap();
        let b = make_builder(dir.path(), true);
        let cmd = b.build_command().unwrap();
        assert_eq!(get_arg_value(&cmd, "DisableNetwork").unwrap(), "1");
        assert_eq!(
            get_arg_value(&cmd, "__OwningControllerProcess").unwrap(),
            get_pid().to_string().as_str()
        );
    }

    #[cfg(all(not(target_os = "windows"), not(target_os = "macos")))]
    #[test]
    fn has_ld_path() {
        let dir = TempDir::with_prefix("ld-path").unwrap();
        let b = make_builder(dir.path(), true);
        let cmd = b.build_command().unwrap();
        assert!(cmd
            .get_envs()
            .find(|(k, _v)| k == &"LD_LIBRARY_PATH")
            .is_some());
    }

    #[cfg(any(target_os = "windows", target_os = "macos"))]
    #[test]
    fn no_ld_path() {
        let dir = TempDir::with_prefix("ld-path").unwrap();
        let b = make_builder(dir.path(), true);
        let cmd = b.build_command().unwrap();
        assert!(cmd
            .get_envs()
            .find(|(k, _v)| k == &"LD_LIBRARY_PATH")
            .is_none());
    }

    #[test]
    fn format_unix() {
        assert_eq!(
            format_ipc(&PathBuf::from("/var/run/tor-control-port")),
            "unix:\"/var/run/tor-control-port\""
        );
        assert_eq!(
            format_ipc(&PathBuf::from("/var/run/control port with spaces")),
            "unix:\"/var/run/control port with spaces\""
        );
        assert_eq!(
            format_ipc(&PathBuf::from("/var/run/control-port-\u{1F9C5}")),
            "unix:\"/var/run/control-port-\\xF0\\x9F\\xA7\\x85\""
        );
    }

    #[test]
    fn format_tcp_brackets_ipv6_hosts() {
        assert_eq!(format_tcp("::1", 9151).unwrap(), "[::1]:9151");
        assert_eq!(format_tcp("[::1]", 9151).unwrap(), "[::1]:9151");
    }

    #[test]
    fn format_tcp_port_zero() {
        assert_eq!(
            format_tcp("127.0.0.1", 0).unwrap_err(),
            ProcessError::InvalidPort,
        );
    }

    #[test]
    fn format_tcp_empty_host() {
        assert_eq!(format_tcp("", 9151).unwrap(), "9151");
    }
}
