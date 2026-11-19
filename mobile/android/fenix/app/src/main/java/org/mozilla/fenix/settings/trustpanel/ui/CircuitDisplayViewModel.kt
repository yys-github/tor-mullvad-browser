package org.mozilla.fenix.settings.trustpanel.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import mozilla.components.browser.engine.gecko.GeckoEngineSession
import mozilla.components.browser.state.selector.selectedTab
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.fenix.ext.components
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.TorAndroidIntegration

class CircuitDisplayViewModel(application: Application) :
    AndroidViewModel(application), TorAndroidIntegration.TorCircuitChangeListener {
    private val components = getApplication<Application>().components
    private val selectedTab = components.core.store.state.selectedTab
    private val torAndroidIntegration = components.core.geckoRuntime.torIntegrationController

    val circuitsStateFlow: MutableStateFlow<Circuits?> by lazy {
        MutableStateFlow(null)
    }

    init {
        torAndroidIntegration.registerTorCircuitChangeListener(this)
        fetchTorCircuitData()
    }

    override fun onCleared() {
        torAndroidIntegration.unregisterTorCircuitChangeListener(this)
    }

    fun fetchTorCircuitData() {
        selectedTab?.let {
            processCircuitData((it.engineState.engineSession as GeckoEngineSession).getTorCircuits())
        }
    }

    fun processCircuitData(torCircuitGeckoResult: GeckoResult<JSONObject?>) {
        torCircuitGeckoResult.then { circuitDataJsonObject ->
            if (circuitDataJsonObject == null) {
                circuitsStateFlow.value = null
                Log.d("CircuitDisplayViewModel", "circuit data fetched, was null")
            } else {
                circuitsStateFlow.value = Circuits(circuitDataJsonObject.getJSONArray("circuits"))
                Log.d("CircuitDisplayViewModel", circuitDataJsonObject.getJSONArray("circuits").toString())
            }
            return@then GeckoResult<Void?>()
        }
    }

    override fun onTorCircuitChange() {
        fetchTorCircuitData()
    }
}

data class IpAddresses(val ipv4: String?, val ipv6: String?) {
    constructor(
        ipAddressesJsonArray: JSONArray,
    ) : this(
        ipv4 = if (ipAddressesJsonArray.length() > 0) ipAddressesJsonArray[0].toString() else null,
        ipv6 = if (ipAddressesJsonArray.length() > 1) ipAddressesJsonArray[1].toString() else null,
    )

    override fun toString(): String {
        var ret = ""
        if (!ipv4.isNullOrBlank()) {
            ret += ipv4
        }
        if (!ipv4.isNullOrBlank() && !ipv6.isNullOrBlank()) {
            ret += ", "
        }
        if (!ipv6.isNullOrBlank()) {
            ret += ipv6
        }
        return ret
    }
}

data class Relay(
    val fingerprint: String,
    val ipAddresses: IpAddresses,
    val isBridge: Boolean,
    val bridgeType: String?,
    val regionCode: String?,
) {
    constructor(
        relayJsonObject: JSONObject,
    ) : this(
        fingerprint = relayJsonObject.getString("fingerprint"),
        ipAddresses = IpAddresses(relayJsonObject.getJSONArray("ipAddrs")),
        isBridge = relayJsonObject.getBoolean("isBridge"),
        bridgeType = relayJsonObject.getString("bridgeType"),
        regionCode = relayJsonObject.getString("regionCode"),
    )
}

data class Circuit(val entryRelay: Relay, val middleRelay: Relay, val exitRelay: Relay) {
    constructor(
        circuitJsonArray: JSONArray,
    ) : this(
        entryRelay =
            Relay(
                circuitJsonArray.getJSONObject(0),
            ),
        middleRelay =
            Relay(
                circuitJsonArray.getJSONObject(1),
            ),
        exitRelay =
            Relay(
                circuitJsonArray.getJSONObject(2),
            ),
    )
}

data class Circuits(val first: Circuit?, val second: Circuit?) {
    constructor(
        circuitsJsonArray: JSONArray,
    ) : this(
        first = if (circuitsJsonArray.length() > 0) Circuit(circuitsJsonArray.getJSONArray(0)) else null,
        second = if (circuitsJsonArray.length() > 1) Circuit(circuitsJsonArray.getJSONArray(1)) else null,
    )

    fun multipleEntryNodes(): Boolean {
        if (this.first?.entryRelay == null || this.second?.entryRelay == null) {
            return false
        }
        return first.entryRelay.ipAddresses != second.entryRelay.ipAddresses
    }

    fun multipleMiddleNodes(): Boolean {
        if (this.first?.middleRelay == null || this.second?.middleRelay == null) {
            return false
        }
        return first.middleRelay.ipAddresses != second.middleRelay.ipAddresses
    }

    fun getEntryRelayInfo(): Pair<Relay?, Relay?> {
        return Pair(first?.entryRelay, second?.entryRelay)
    }

    fun getMiddleRelayInfo(): Pair<Relay?, Relay?> {
        return Pair(first?.middleRelay, second?.middleRelay)
    }

    fun getExitRelayInfo(): Relay? {
        return first?.exitRelay
    }
}
