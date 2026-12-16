package org.mozilla.fenix.torbrowser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import mozilla.components.support.test.TorBrowserTest
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.mozilla.fenix.settings.trustpanel.ui.Circuit
import org.mozilla.fenix.settings.trustpanel.ui.CircuitDisplayPreviewParameter
import org.mozilla.fenix.settings.trustpanel.ui.Circuits
import org.mozilla.fenix.settings.trustpanel.ui.CircuitsInfo
import org.mozilla.fenix.settings.trustpanel.ui.IpAddresses
import org.mozilla.fenix.settings.trustpanel.ui.Relay
import org.mozilla.fenix.settings.trustpanel.ui.tryGetJSONArray

@TorBrowserTest
class CircuitDisplayTests {
    val exampleSinglePathCircuitNoJSON =
        CircuitsInfo(
            domain = "torproject.org",
            circuits =
                Circuits(
                    first =
                        Circuit(
                            entryRelay =
                                Relay(
                                    fingerprint = "62F30D00BE3F05376AEF2D9B985975D1223D26CE",
                                    ipAddresses =
                                        IpAddresses(
                                            ipv4 = "64.65.0.34",
                                            ipv6 = null,
                                        ),
                                    isBridge = false,
                                    bridgeType = "",
                                    regionCode = "",
                                ),
                            middleRelay =
                                Relay(
                                    fingerprint = "E4E10A813E71AAECC9A860FBD4BD84D2F348281D",
                                    ipAddresses =
                                        IpAddresses(
                                            ipv4 = "45.137.70.43",
                                            ipv6 = "2a0e:97c0:3ea:118::1",
                                        ),
                                    isBridge = false,
                                    bridgeType = "",
                                    regionCode = "",
                                ),
                            exitRelay =
                                Relay(
                                    fingerprint = "D00795330D77C75344C54FB8800531FAB3C40FBE",
                                    ipAddresses =
                                        IpAddresses(
                                            ipv4 = "104.244.77.208",
                                            ipv6 = "2605:6400:30:f503::1",
                                        ),
                                    isBridge = false,
                                    bridgeType = "",
                                    regionCode = "",
                                ),
                        ),
                    second = null,
                ),
        )

    val exampleSinglePathCircuitJSONObject =
        JSONObject(
            """
            {
              "domain": "torproject.org",
              "circuits": [
                [
                  {
                    "fingerprint": "62F30D00BE3F05376AEF2D9B985975D1223D26CE",
                    "ipAddrs": [
                      "64.65.0.34"
                    ],
                    "isBridge": false,
                    "bridgeType": "",
                    "regionCode": ""
                  },
                  {
                    "fingerprint": "E4E10A813E71AAECC9A860FBD4BD84D2F348281D",
                    "ipAddrs": [
                      "45.137.70.43",
                      "2a0e:97c0:3ea:118::1"
                    ],
                    "isBridge": false,
                    "bridgeType": "",
                    "regionCode": ""
                  },
                  {
                    "fingerprint": "D00795330D77C75344C54FB8800531FAB3C40FBE",
                    "ipAddrs": [
                      "104.244.77.208",
                      "2605:6400:30:f503::1"
                    ],
                    "isBridge": false,
                    "bridgeType": "",
                    "regionCode": ""
                  }
                ]
              ]
            }
            """
                .trimIndent(),
        )

    @Test
    fun `singlePathCircuitPreviewParameter did not change`() {
        assertEquals(
            expected = exampleSinglePathCircuitNoJSON,
            actual = CircuitDisplayPreviewParameter().exampleSinglePathCircuit,
        )
    }

    @Test
    fun `circuit class is properly parsed from simple single circuit JSON`() {
        assertEquals(
            expected = exampleSinglePathCircuitNoJSON,
            actual =
                CircuitsInfo(
                    circuitsInfoJSONObject = exampleSinglePathCircuitJSONObject,
                ),
        )
    }

    @Test
    fun `CircuitsInfo accepts basic JSON object`() {
        assertEquals(
            "torproject.org",
            CircuitsInfo(
                    JSONObject(
                        """{"domain":"torproject.org"}""",
                    ),
                )
                .domain,
        )
    }

    @Test
    fun `extract domain from CircuitsInfo no JSON`() {
        assertEquals(
            "torproject.org",
            CircuitsInfo(domain = "torproject.org", circuits = null).domain,
        )
    }

    @Test
    fun `JSON sanity check2`() {
        assertNotEquals(
            JSONObject().toString(),
            JSONObject("""{"domain":"torproject.org"}""").toString(),
        )
    }

    @Test
    fun `properly extracts domain with JSON`() {
        assertEquals(
            "torproject.org",
            CircuitsInfo(
                    JSONObject(
                        """{"domain":"torproject.org","circuits":[]}""",
                    ),
                )
                .domain,
        )
    }

    @Test
    fun `extract property`() {
        assertEquals(
            "torproject.org",
            CircuitDisplayPreviewParameter().exampleSinglePathCircuit.domain,
        )
    }

    @Test
    fun `empty circuit checks`() {
        assertEquals(CircuitsInfo(null, Circuits(null, null)), CircuitsInfo(JSONObject("{}")))
        assertEquals(
            CircuitsInfo(null, Circuits(null, null)),
            CircuitsInfo(null),
        )
        assertEquals(CircuitsInfo(null, Circuits(null, null)), CircuitDisplayPreviewParameter().exampleNoPathCircuit)
    }

    @Test
    fun `tryGetJsonArray() works with empty in simple case`() {
        assertEquals(
            JSONArray(
                    """
                    []
                    """
                        .trimIndent(),
                )
                .toString(),
            JSONObject(
                    """
                    {
                      simpleArray: []
                    }
                    """
                        .trimIndent(),
                )
                .tryGetJSONArray("simpleArray")
                .toString(),
        )
    }

    @Test
    fun `tryGetJsonArray() works with array size one in simple case`() {
        assertEquals(
            JSONArray(
                    """
                    ["asdf"]
                    """
                        .trimIndent(),
                )
                .toString(),
            JSONObject(
                    """
                    {
                      simpleArray: ["asdf"]
                    }
                    """
                        .trimIndent(),
                )
                .tryGetJSONArray("simpleArray")
                .toString(),
        )
    }

    @Test
    fun `tryGetJsonArray() returns null when JSONObject empty`() {
        assertNull(
            JSONObject(
                    """
                    {
                    }
                    """
                        .trimIndent(),
                )
                .tryGetJSONArray("simpleArray"),
        )
    }

    @Test
    fun `tryGetJsonArray() returns null when JSONArray not found`() {
        assertNull(
            JSONObject(
                    """
                    {
                      notAnArray: ""
                    }
                    """
                        .trimIndent(),
                )
                .tryGetJSONArray("simpleArray"),
        )
    }

    @Test
    fun `tryGetJsonArray() throws when JSONArray not found, but there is an object with the searched name`() {
        assertFailsWith(
            JSONException::class,
        ) {
            JSONObject(
                    """
                    {
                      notAnArray: ""
                    }
                    """
                        .trimIndent(),
                )
                .tryGetJSONArray("notAnArray")
        }
    }

    @Test
    fun `tryGetJsonArray() properly extracts circuits from singlePathCircuit`() {
        assertEquals(
            exampleSinglePathCircuitJSONObject.tryGetJSONArray("circuits").toString(),
            JSONArray(
                    """
                    [
                      [
                        {
                          "fingerprint": "62F30D00BE3F05376AEF2D9B985975D1223D26CE",
                          "ipAddrs": [
                            "64.65.0.34"
                          ],
                          "isBridge": false,
                          "bridgeType": "",
                          "regionCode": ""
                        },
                        {
                          "fingerprint": "E4E10A813E71AAECC9A860FBD4BD84D2F348281D",
                          "ipAddrs": [
                            "45.137.70.43",
                            "2a0e:97c0:3ea:118::1"
                          ],
                          "isBridge": false,
                          "bridgeType": "",
                          "regionCode": ""
                        },
                        {
                          "fingerprint": "D00795330D77C75344C54FB8800531FAB3C40FBE",
                          "ipAddrs": [
                            "104.244.77.208",
                            "2605:6400:30:f503::1"
                          ],
                          "isBridge": false,
                          "bridgeType": "",
                          "regionCode": ""
                        }
                      ]
                    ]
                    """
                        .trimIndent(),
                )
                .toString(),
        )
    }

    @Test
    fun `tryGetJSONArray works the same as getJSONArray when array is found`() {
        assertEquals(
            exampleSinglePathCircuitJSONObject.getJSONArray("circuits"),
            exampleSinglePathCircuitJSONObject.tryGetJSONArray("circuits"),
        )
    }

    @Test
    fun `tryGetJSONArray() returns null when JSONObject is null JSONArray not found`() {
        assertNull(
            JSONObject().tryGetJSONArray("circuits"),
        )
    }
}
