package org.mozilla.fenix.settings.trustpanel.ui

import androidx.annotation.VisibleForTesting
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.json.JSONObject

@VisibleForTesting
class CircuitDisplayPreviewParameter : PreviewParameterProvider<CircuitsInfo?> {

    @VisibleForTesting
    override val values: Sequence<CircuitsInfo?>
        get() =
            sequenceOf(
                exampleSinglePathCircuit,
                exampleMultiPathCircuit,
                exampleOnionSinglePathCircuit,
                exampleOnionMultiPathCircuit,
                exampleBridgeSinglePathCircuit,
                exampleBridgeMultiPathCircuit,
                exampleSingleBridgeMultiPathCircuit,
                exampleNoPathCircuit,
                null,
            )

    @VisibleForTesting
    val exampleSinglePathCircuit: CircuitsInfo =
        CircuitsInfo(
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
            ),
        )

    val exampleMultiPathCircuit =
        CircuitsInfo(
            JSONObject(
                """
                {
                  "domain": "torproject.org",
                  "circuits": [
                    [
                      {
                        "fingerprint": "ECB6A3F781A8B9612C4E3EF5F5AFC56E2D5D122D",
                        "ipAddrs": [
                          "45.14.135.183"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "D9FC4DD78454FB6735FD080EB91837239432D8F0",
                        "ipAddrs": [
                          "141.227.165.150",
                          "2001:41d0:ab0a:0:f816:3eff:fea2:ff68"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "0D39909B37AAC2BC742305EE72DF1F0FD187D4EE",
                        "ipAddrs": [
                          "185.220.101.30",
                          "2a0b:f4c2::30"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      }
                    ],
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
                        "fingerprint": "79F94E439498B4FDA5EBDCC99749F1DA3F6F86BB",
                        "ipAddrs": [
                          "213.239.213.220",
                          "2a01:4f8:a0:8070::2"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "0D39909B37AAC2BC742305EE72DF1F0FD187D4EE",
                        "ipAddrs": [
                          "185.220.101.30",
                          "2a0b:f4c2::30"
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
            ),
        )

    val exampleOnionSinglePathCircuit =
        CircuitsInfo(
            JSONObject(
                """
                {
                  "domain": "2gzyxa5ihm7nsggfxnu52rck2vv4rvmdlkiu3zzui5du4xyclen53wid.onion",
                  "circuits": [
                    [
                      {
                        "fingerprint": "ECB6A3F781A8B9612C4E3EF5F5AFC56E2D5D122D",
                        "ipAddrs": [
                          "45.14.135.183"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "EF2C4BA7F7D3499FD042A0DB5E824F21429FF6CF",
                        "ipAddrs": [
                          "46.4.96.24",
                          "2a01:4f8:140:8229::2"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "74536B5436549D77EB9A148E19E4BB6F8285D5E8",
                        "ipAddrs": [
                          "193.108.53.121"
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
            ),
        )

    val exampleOnionMultiPathCircuit =
        CircuitsInfo(
            JSONObject(
                """
                {
                  "domain": "2gzyxa5ihm7nsggfxnu52rck2vv4rvmdlkiu3zzui5du4xyclen53wid.onion",
                  "circuits": [
                    [
                      {
                        "fingerprint": "1499D3B81B967C47F18AAC9C1C59576E8CF4F01D",
                        "ipAddrs": [
                          "87.106.135.148",
                          "2a01:239:319:100::1"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "CEB8E1650F4DC408F8178EAE4D0D0238BC4CCE43",
                        "ipAddrs": [
                          "188.165.0.43"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "76F8A367B368ACE147A81E5F976A29647F1CA6BF",
                        "ipAddrs": [
                          "192.42.116.44",
                          "2001:67c:e60:c0c:192:42:116:44"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      }
                    ],
                    [
                      {
                        "fingerprint": "C3F7F3E1E32A64B22B2F0734E7C7A312F993D102",
                        "ipAddrs": [
                          "65.108.72.156",
                          "2a01:4f9:6b:48a3::1"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "BCB41A4BAE884CF70CD3117CBC824A8AA6B23019",
                        "ipAddrs": [
                          "79.117.124.115"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "76F8A367B368ACE147A81E5F976A29647F1CA6BF",
                        "ipAddrs": [
                          "192.42.116.44",
                          "2001:67c:e60:c0c:192:42:116:44"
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
            ),
        )

    val exampleBridgeSinglePathCircuit =
        CircuitsInfo(
            JSONObject(
                // Removed bridge IP address and fingerprint
                """
                {
                  "domain": "torproject.org",
                  "circuits": [
                    [
                      {
                        "fingerprint": "0",
                        "ipAddrs": [
                          "0.0.0.0"
                        ],
                        "isBridge": true,
                        "bridgeType": "obfs4",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "EAF1AAB8EE4B8FD72819188E8C6D36BE8CB62FC3",
                        "ipAddrs": [
                          "51.75.140.138"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "2D2A8756BCC7619CF9586902F1610D2D40D6746A",
                        "ipAddrs": [
                          "185.220.101.17",
                          "2a0b:f4c2::17"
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
            ),
        )

    val exampleBridgeMultiPathCircuit =
        CircuitsInfo(
            JSONObject(
                // Removed bridge IP addresses and fingerprints
                """
                {
                  "domain": "torproject.org",
                  "circuits": [
                    [
                      {
                        "fingerprint": "0",
                        "ipAddrs": [
                          "0.0.0.0"
                        ],
                        "isBridge": true,
                        "bridgeType": "obfs4",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "37DDF1906EE3DB96130A717EA54667C64DAC78DF",
                        "ipAddrs": [
                          "202.61.224.179",
                          "2a03:4000:56:c1b::1"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "2D1C150271D748B14DC81FD5AA7C4031548CEADB",
                        "ipAddrs": [
                          "204.8.96.100",
                          "2620:7:6003::e664"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      }
                    ],
                    [
                      {
                        "fingerprint": "0",
                        "ipAddrs": [
                          "0.0.0.1"
                        ],
                        "isBridge": true,
                        "bridgeType": "obfs4",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "B1F1CDE96E9DC0AB68F833C0370F7F0F43E29F70",
                        "ipAddrs": [
                          "185.220.101.135",
                          "2a0b:f4c2:1::135"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "2D1C150271D748B14DC81FD5AA7C4031548CEADB",
                        "ipAddrs": [
                          "204.8.96.100",
                          "2620:7:6003::e664"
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
            ),
        )

    val exampleSingleBridgeMultiPathCircuit =
        CircuitsInfo(
            JSONObject(
                // Removed bridge IP address and fingerprint
                """
                {
                  "domain": "torproject.org",
                  "circuits": [
                    [
                      {
                        "fingerprint": "0",
                        "ipAddrs": [
                          "0.0.0.0"
                        ],
                        "isBridge": true,
                        "bridgeType": "obfs4",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "B017B46A480A155AD211CBB42AF86D98C45D9CD0",
                        "ipAddrs": [
                          "188.165.0.43"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "D0FC21D1139403F88F4BED8B7834EF4B2DF12D27",
                        "ipAddrs": [
                          "204.8.96.80",
                          "2620:7:6003::ffff:c759:e650"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      }
                    ],
                    [
                      {
                        "fingerprint": "0",
                        "ipAddrs": [
                          "0.0.0.0"
                        ],
                        "isBridge": true,
                        "bridgeType": "obfs4",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "E9463F2B9FD9AEEA170F12C99E8773106D25BE92",
                        "ipAddrs": [
                          "88.99.146.237",
                          "2a01:4f8:10a:2b2c::2"
                        ],
                        "isBridge": false,
                        "bridgeType": "",
                        "regionCode": ""
                      },
                      {
                        "fingerprint": "D0FC21D1139403F88F4BED8B7834EF4B2DF12D27",
                        "ipAddrs": [
                          "204.8.96.80",
                          "2620:7:6003::ffff:c759:e650"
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
            ),
        )

    val exampleNoPathCircuit = CircuitsInfo(JSONObject("{}"))
}
