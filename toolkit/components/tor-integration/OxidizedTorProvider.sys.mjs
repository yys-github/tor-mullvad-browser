/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

import {
  OxidationAdapters,
  promisifyMethod,
} from "moz-src:///toolkit/components/tor-integration/OxidationAdapters.sys.mjs";
import { TorProviderBase } from "moz-src:///toolkit/components/tor-launcher/TorProviderBase.sys.mjs";

const lazy = {};

ChromeUtils.defineLazyGetter(lazy, "logger", () => {
  return console.createInstance({
    // Share preference with TorProvider.
    maxLogLevelPref: "browser.tor_provider.log_level",
    prefix: "OxidizedTorProvider",
  });
});

ChromeUtils.defineESModuleGetters(lazy, {
  TorProxyType: "moz-src:///toolkit/modules/TorSettings.sys.mjs",
  TorSettings: "moz-src:///toolkit/modules/TorSettings.sys.mjs",
});

/**
 * The base class for oxidized providers.
 *
 * We expect all oxidized providers to return the same data structures,
 * therefore we have this common class that handles the plumbing between Rust
 * and JavaScript.
 *
 * Every provider is expected to have a corresponding class that must implement
 * only one method (_makeNative) to create an instance of torITorProvider.
 */
class OxidizedTorProvider extends TorProviderBase {
  #native;
  #initCanceled = null;

  _makeNative(_callback) {
    throw new Error("Not implemented for the base class.");
  }

  // TorProvider implementation

  async _initInternal() {
    const { promise, resolve, reject } = Promise.withResolvers();
    // This function is used to cancel the initialization.
    // We rely on the fact that we expect to use this wrapper only for native
    // providers. Therefore, if we try to resolve the promise after it has
    // already been rejected, the provider will be as a matter of fact deleted,
    // and this should call the native destructor.
    this.#initCanceled = () => reject(new Error("initialization canceled"));
    try {
      this._makeNative({
        onSuccess: provider => {
          resolve(provider);
        },
        onError(message) {
          lazy.logger.error(
            `Creation of the native torITorProvider object failed: ${message}`
          );
          reject(new Error(message));
        },
      });
    } catch (e) {
      lazy.logger.error("_makeNative failed on the JS side", e);
      reject(e);
    }

    try {
      this.#native = await promise;
    } finally {
      this.#initCanceled = null;
    }
    this.#native.setCloseHandler(() => this._stoppedInternal());

    try {
      await lazy.TorSettings.initializedPromise;
      await lazy.TorSettings.setTorProvider(this);
    } catch (e) {
      lazy.logger.warn(
        "Failed to initialize TorSettings or to write our initial settings. Continuing the initialization anyway.",
        e
      );
    }
  }

  _uninitInternal() {
    if (this.#initCanceled) {
      this.#initCanceled();
    } else if (this.#native) {
      this.#native.close();
    } else {
      lazy.logger.warn("Tried to close the native provider before it was set.");
    }
    this._stoppedInternal();
  }

  async writeBridgeSettings(bridges) {
    const lines = bridges?.enabled ? bridges.bridge_strings : [];
    await promisifyMethod(this.#native, "writeBridgeSettings", lines);
  }

  async writeProxySettings(proxy) {
    let settings = {
      type: Ci.torITorProxySettings.DIRECT,
      host: "",
      port: 0,
      username: "",
      password: "",
    };

    if (proxy.enabled) {
      let { type, address: host, port, username, password } = proxy;
      switch (type) {
        case lazy.TorProxyType.Socks4:
          type = Ci.torITorProxySettings.SOCKS4;
          break;
        case lazy.TorProxyType.Socks5:
          type = Ci.torITorProxySettings.SOCKS5;
          break;
        case lazy.TorProxyType.HTTPS:
          type = Ci.torITorProxySettings.HTTPS;
          break;
        default:
          throw new Error(`Invalid proxy type ${type}`);
      }
      if (
        type !== lazy.TorProxyType.Socks5 &&
        type !== lazy.TorProxyType.HTTPS
      ) {
        username = "";
        password = "";
      }
      settings = {
        type,
        host,
        port,
        username,
        password,
      };
    }

    await promisifyMethod(this.#native, "writeProxySettings", settings);
  }

  async writeFirewallSettings(firewall) {
    const ports = firewall.enabled ? firewall.allowed_ports : [];
    await promisifyMethod(this.#native, "writeFirewallSettings", ports);
  }

  async flushSettings() {
    await promisifyMethod(this.#native, "flushSettings");
  }

  async connect() {
    await promisifyMethod(this.#native, "connect");
  }

  async stopBootstrap() {
    await promisifyMethod(this.#native, "stopBootstrap");
  }

  async newnym() {
    await promisifyMethod(this.#native, "newnym");
  }

  async getPluggableTransports() {
    return OxidationAdapters.convertPluggableTransports(
      await promisifyMethod(this.#native, "getPluggableTransports")
    );
  }

  async onionAuthAdd(address, b64PrivateKey, isPermanent) {
    await promisifyMethod(
      this.#native,
      "onionAuthAdd",
      address,
      b64PrivateKey,
      isPermanent
    );
  }

  async onionAuthRemove(address) {
    await promisifyMethod(this.#native, "onionAuthRemove", address);
  }

  async onionAuthViewKeys() {
    return OxidationAdapters.convertOnionKeys(
      await promisifyMethod(this.#native, "onionAuthViewKeys")
    );
  }

  get currentBridge() {
    // TODO: Adapt the values.
    return JSON.parse(this.#native.currentBridge);
  }
}

/**
 * A C-tor TorProvider implemented in Rust.
 */
export class OxidizedCtorProvider extends OxidizedTorProvider {
  async _makeNative(callback) {
    if (!Services.tor) {
      throw new Error("The Tor service is not available!");
    }
    Services.tor.createCtorProvider(callback);
  }
}

/**
 * An Arti TorProvider.
 */
export class ArtiProvider extends OxidizedTorProvider {
  constructor() {
    super();
    if (!Services.tor) {
      throw new Error("The Tor service is not available!");
    }
  }

  async _makeNative(callback) {
    Services.tor.createArtiProvider(callback);
  }
}
