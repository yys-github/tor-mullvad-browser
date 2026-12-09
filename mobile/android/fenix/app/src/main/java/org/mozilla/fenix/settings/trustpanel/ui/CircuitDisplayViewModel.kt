package org.mozilla.fenix.settings.trustpanel.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import mozilla.components.browser.engine.gecko.GeckoEngineSession
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.support.ktx.android.org.json.tryGetString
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

    val TAG = "CircuitDisplayViewModel"

    val circuitsInfoStateFlow: MutableStateFlow<CircuitsInfo?> by lazy {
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
                circuitsInfoStateFlow.value = null
                Log.d(TAG, "circuit data fetched, was null")
            } else {
                circuitsInfoStateFlow.value = CircuitsInfo(circuitDataJsonObject)
                Log.d(TAG, circuitsInfoStateFlow.value.toString())
                Log.d(TAG, circuitDataJsonObject.toString())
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
        return buildList {
            if (!ipv4.isNullOrBlank()) add(ipv4)
            if (!ipv6.isNullOrBlank()) add(ipv6)
        }.joinToString()
    }
}

data class Relay(
    val fingerprint: String?,
    val ipAddresses: IpAddresses,
    val isBridge: Boolean,
    val bridgeType: String?,
    val regionCode: String?,
) {
    constructor(
        relayJsonObject: JSONObject,
    ) : this(
        fingerprint = relayJsonObject.tryGetString("fingerprint"),
        ipAddresses = IpAddresses(relayJsonObject.getJSONArray("ipAddrs")),
        isBridge = relayJsonObject.getBoolean("isBridge"),
        bridgeType = relayJsonObject.tryGetString("bridgeType"),
        regionCode = relayJsonObject.tryGetString("regionCode"),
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
        circuitsJsonArray: JSONArray?,
    ) : this(
        first = circuitsJsonArray?.length()?.let { if (it > 0) Circuit(circuitsJsonArray.getJSONArray(0)) else null },
        second = circuitsJsonArray?.length()?.let { if (it > 1) Circuit(circuitsJsonArray.getJSONArray(1)) else null },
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

data class CircuitsInfo(val domain: String?, val circuits: Circuits?) {
    constructor(
        circuitsInfoJSONObject: JSONObject?
    ) : this (
        domain = circuitsInfoJSONObject?.tryGetString("domain"),
        circuits = Circuits(circuitsInfoJSONObject?.tryGetJSONArray("circuits"))
    )
}

// Follows the pattern of other tryGet() functions in JSONObject.kt
fun JSONObject.tryGetJSONArray(string: String): JSONArray? = if (isNull(string)) null else getJSONArray(string)
