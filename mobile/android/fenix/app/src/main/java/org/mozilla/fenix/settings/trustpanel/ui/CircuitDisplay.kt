package org.mozilla.fenix.settings.trustpanel.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mozilla.components.compose.base.button.IconButton
import mozilla.components.compose.base.button.TextButton
import mozilla.components.compose.base.theme.Theme
import mozilla.components.support.ktx.kotlin.isOnionUrl
import mozilla.components.ui.colors.NovaColors
import mozilla.components.ui.colors.PhotonColors
import org.json.JSONArray
import org.mozilla.fenix.R
import org.mozilla.fenix.components.menu.compose.MenuGroup
import org.mozilla.fenix.theme.FirefoxTheme

@Composable
fun CircuitDisplay(
    modifier: Modifier,
    circuitsInfo: Circuits?,
    websiteUrl: String,
    onNewCircuitClick: () -> Unit,
) {
    MenuGroup {
        Column(
            modifier = modifier,
        ) {
            Row(Modifier.fillMaxWidth()) {
                Column(
                    modifier = modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
                ) {
                    Row {
                        Text(
                            stringResource(R.string.tor_circuit_for_this_site),
                            style =
                                TextStyle(
                                    fontSize = 16.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight(500),
                                    color = PhotonColors.LightGrey05,
                                    letterSpacing = 0.15.sp,
                                ),
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                        Spacer(Modifier.size(8.dp))
                        if (circuitsInfo?.first == null && circuitsInfo?.second == null) {
                            PathButton(stringResource(R.string.no_path))
                        } else if (circuitsInfo.multipleEntryNodes() || circuitsInfo.multipleMiddleNodes()) {
                            PathButton(stringResource(R.string.multi_path))
                        } else if (!circuitsInfo.multipleEntryNodes() || !circuitsInfo.multipleMiddleNodes()) {
                            PathButton(stringResource(R.string.single_path))
                        }
                    }
                    Spacer(Modifier.size(4.dp))
                    Text(
                        stringResource(
                            R.string.if_the_site_loads_too_slowly_or_does_not_load_at_all_try_requesting_a_new_circuit,
                        ),
                        style =
                            TextStyle(
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight(400),
                                color = PhotonColors.LightGrey40,
                                letterSpacing = 0.4.sp,
                            ),
                    )
                }
                IconButton(
                    onClick = {},
                    contentDescription = null,
                ) {
                    Image(
                        painter = painterResource(mozilla.components.ui.icons.R.drawable.mozac_ic_chevron_right_24),
                        contentDescription = null,
                    )
                }
            }

            HorizontalDivider(Modifier, 2.dp, NovaColors.VioletDesaturated90)

            Spacer(Modifier.size(10.dp))

            CircuitList(circuitsInfo, websiteUrl)

            NewCircuitButton(onNewCircuitClick)

            Spacer(Modifier.size(12.dp))
        }
    }
}

@Composable
private fun PathButton(
    text: String,
    textColor: Color = PhotonColors.Violet10,
) {
    Text(
        text = text,
        style =
            TextStyle(
                fontSize = 14.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight(500),
                color = textColor,
                textAlign = TextAlign.Center,
                letterSpacing = 0.25.sp,
            ),
        modifier =
            Modifier.border(width = 1.dp, color = PhotonColors.LightGrey80, shape = RoundedCornerShape(size = 100.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clickable(
                    onClick = { /* TODO navigate to circuit info screen */ },
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.circuit_display_learn_more_a11y),
                ),
    )
}

@Composable
private fun ColumnScope.NewCircuitButton(onNewCircuitClick: () -> Unit) {
    TextButton(
        text = stringResource(R.string.protection_panel_new_circuit_for_this_site),
        onClick = onNewCircuitClick,
        modifier =
            Modifier.border(
                    width = 1.dp,
                    color = PhotonColors.LightGrey80,
                    shape = RoundedCornerShape(size = 100.dp),
                )
                .fillMaxWidth(.9f)
                .align(Alignment.CenterHorizontally),
    )
}

@Composable
private fun CircuitList(
    circuitsInfo: Circuits?,
    websiteUrl: String,
    paddingValues: PaddingValues =
        PaddingValues(
            horizontal = FirefoxTheme.layout.space.dynamic200 - 2.dp,
            vertical = 0.dp,
        ),
) {
    Spacer(Modifier.size(6.dp))
    if (circuitsInfo?.first == null && circuitsInfo?.second == null) {
        return
    }
    Column(
        modifier = Modifier.padding(paddingValues = paddingValues),
    ) {
        val headlineTextStyle =
            TextStyle(
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight(400),
                color = PhotonColors.LightGrey05,
                letterSpacing = 0.5.sp,
            )

        val descriptionTextStyle =
            TextStyle(
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight(400),
                color = PhotonColors.LightGrey40,
                letterSpacing = 0.5.sp,
            )

        CircuitNode(
            headLine = stringResource(R.string.this_browser),
            headlineTextStyle = headlineTextStyle,
            firstNode = true,
        )

        if (circuitsInfo.multipleEntryNodes()) {
            HopDiverging()
        }

        val entryRelayTitle: String =
            if (circuitsInfo.first?.entryRelay?.isBridge == true || circuitsInfo.second?.entryRelay?.isBridge == true) {
                stringResource(R.string.entry_relay_bridge)
            } else {
                stringResource(R.string.entry_relay_guard)
            }
        CircuitNode(
            headLine = entryRelayTitle,
            headlineTextStyle = headlineTextStyle,
            description = stringResource(R.string.your_entrance_to_the_tor_network),
            descriptionTextStyle = descriptionTextStyle,
            relayInfo = circuitsInfo.getEntryRelayInfo(),
            onClick = { /* TODO Navigate to Entry relays info screen */ },
        )
        if (circuitsInfo.multipleEntryNodes() && !circuitsInfo.multipleMiddleNodes()) {
            HopConverging()
        } else if (!circuitsInfo.multipleEntryNodes() && circuitsInfo.multipleMiddleNodes()) {
            HopDiverging()
        }
        CircuitNode(
            headLine = stringResource(R.string.middle_relay),
            headlineTextStyle = headlineTextStyle,
            description = stringResource(R.string.adds_an_extra_layer_of_privacy),
            descriptionTextStyle = descriptionTextStyle,
            relayInfo = circuitsInfo.getMiddleRelayInfo(),
            onClick = { /* TODO Navigate to middle relays info screen */ },
        )
        if (circuitsInfo.multipleMiddleNodes()) {
            HopConverging()
        }
        val exitRelayTitle: String =
            if (websiteUrl.isOnionUrl()) {
                stringResource(R.string.rendezvous_point)
            } else {
                stringResource(R.string.exit_relay)
            }
        val exitRelayDescription: String =
            if (websiteUrl.isOnionUrl()) {
                stringResource(R.string.rendezvous_point_description)
            } else {
                stringResource(R.string.how_you_appear_on_the_internet)
            }
        CircuitNode(
            headLine = exitRelayTitle,
            headlineTextStyle = headlineTextStyle,
            description = exitRelayDescription,
            descriptionTextStyle = descriptionTextStyle,
            relayInfo = Pair(circuitsInfo.getExitRelayInfo(), null), // There is only ever one exit relay
            onClick = { /* TODO Navigate to exit relay info screen */ },
        )

        if (websiteUrl.isOnionUrl()) {
            Column {
                Row {
                    Image(
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 6.dp),
                        painter = painterResource(R.drawable.dots),
                        contentDescription = null,
                    )
                    Spacer(Modifier.size(15.dp))
                    Text(
                        text = stringResource(R.string.onion_site_relays),
                        style = headlineTextStyle,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
                VerticalCircuitLine(modifier = Modifier.height(height = 13.dp))
            }
        }

        val websiteDescription: String? =
            if (websiteUrl.isOnionUrl()) {
                stringResource(R.string.some_parts_of_this_site_may_use_a_different_circuit)
            } else null
        CircuitNode(
            headLine = websiteUrl,
            headlineTextStyle = headlineTextStyle,
            lastNode = true,
            description = websiteDescription,
            descriptionTextStyle =
                TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight(400),
                    color = PhotonColors.LightGrey40,
                    letterSpacing = 0.4.sp,
                ),
        )
        Spacer(Modifier.size(22.dp))
    }
}

@Composable
private fun VerticalCircuitLine(
    modifier: Modifier = Modifier,
    color: Color = PhotonColors.Violet10,
    verticalExtensionUp: Dp = 0.dp,
    verticalExtensionDown: Dp = 0.dp,
) {
    Canvas(
        modifier = modifier.width(16.dp).height(IntrinsicSize.Max),
    ) {
        val lineSize = Size(2.dp.toPx(), size.height + verticalExtensionUp.toPx() + verticalExtensionDown.toPx())
        drawRect(
            color = color,
            size = lineSize,
            topLeft =
                Offset(
                    center.x - (lineSize.width / 2),
                    0f - verticalExtensionUp.toPx() + verticalExtensionDown.toPx(),
                ),
        )
    }
}

@Composable
private fun HopConverging() {
    HopDiverging(modifier = Modifier.scale(scaleX = 1f, scaleY = -1f))
}

@Composable
private fun HopDiverging(
    modifier: Modifier = Modifier,
    color: Color = PhotonColors.Violet10,
) {
    Canvas(
        modifier = modifier.width(32.dp).height(13.dp),
    ) {
        // In order to fine tune the display and not have gaps between lines, many of these values are set to be
        // slightly higher or lower in order to fine tune them and make them fit together
        drawRect(
            color = color,
            topLeft = Offset(x = 7.dp.toPx(), y = 0f),
            size = Size(width = 2.dp.toPx(), height = 13.3.dp.toPx()),
        )
        drawRect(
            color = color,
            topLeft = Offset(8.8.dp.toPx(), 7.dp.toPx()),
            size = Size(width = 18.5.dp.toPx(), height = 2.dp.toPx()),
        )
        drawArc(
            color = color,
            startAngle = -90f,
            useCenter = true,
            sweepAngle = 90f,
            size = Size(width = 4.dp.toPx(), 4.dp.toPx()),
            topLeft = Offset(x = 25.dp.toPx(), y = 7.dp.toPx()),
        )
        drawRect(
            color = color,
            topLeft = Offset(27.dp.toPx(), 8.85.dp.toPx()),
            size = Size(width = 2.dp.toPx(), height = 4.44.dp.toPx()),
        )
    }
}

/**
 * @param painter painter for the associated node. This could be a pink circle (like for the first or last nodes), a
 *   region flag, a bridge icon, or anything that should be displayed at a specific node
 * @param description The description for the painter. This is primarily used for accessibility
 */
data class CircuitIcon(val painter: Painter, val description: String?)

@Composable
fun resolveIcon(relay: Relay?): CircuitIcon {
    if (relay == null) {
        return CircuitIcon(
            painterResource(R.drawable.circuit_circle),
            null,
        ) // Used for first and last nodes. ("This browser" and the website, not the entry and exit nodes)
    }
    if (relay.isBridge) {
        return CircuitIcon(painterResource(R.drawable.bridge_acorn), description = stringResource(R.string.bridge_icon_a11y))
    }

    return when (relay.regionCode) {
        // Until we have GeoIP files, we will always need to use the fallback tb#45463
        else ->
            CircuitIcon(
                painterResource(mozilla.components.ui.icons.R.drawable.mozac_ic_globe_16),
                null,
            ) // fallback for when region not found
    }
}

@Composable
private fun CircuitNode(
    headLine: String,
    headlineTextStyle: TextStyle,
    description: String? = null,
    descriptionTextStyle: TextStyle? = null,
    relayInfo: Pair<Relay?, Relay?>? = null,
    firstNode: Boolean = false,
    lastNode: Boolean = false,
    onClick: () -> Unit = {},
) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Max).fillMaxWidth(),
    ) {
        PainterLine(resolveIcon(relayInfo?.first), firstNode = firstNode, lastNode = lastNode)
        Spacer(Modifier.size(4.dp))
        relayInfo?.second?.let {
            PainterLine(resolveIcon(relayInfo.second), firstNode = firstNode, lastNode = lastNode)
        }

        Spacer(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f, fill = true)) {
            Spacer(Modifier.size(4.dp))
            Text(
                text = headLine,
                style = headlineTextStyle,
                maxLines = if (lastNode) 1 else 2,
                overflow = TextOverflow.MiddleEllipsis,
            )
            if (description != null && descriptionTextStyle != null) {
                Text(
                    text = description,
                    style = descriptionTextStyle,
                )
                // Stop showing the IP addresses here once we have GeoIP tb#45463
                if (relayInfo?.first != null && relayInfo.first?.regionCode.isNullOrBlank()) {
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = relayInfo.first?.ipAddresses.toString(),
                        style = descriptionTextStyle,
                        maxLines = 1,
                        overflow = TextOverflow.MiddleEllipsis,
                    )
                }
                if (relayInfo?.second != null && relayInfo.second?.regionCode.isNullOrBlank()) {
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = relayInfo.second!!.ipAddresses.toString(),
                        style = descriptionTextStyle,
                        maxLines = 1,
                        overflow = TextOverflow.MiddleEllipsis,
                    )
                }
            }
            if (!lastNode) {
                Spacer(Modifier.size(12.dp))
            }
        }
        if (relayInfo != null) {
            Image(
                modifier = Modifier.align(Alignment.CenterVertically),
                painter = painterResource(mozilla.components.ui.icons.R.drawable.mozac_ic_chevron_right_24),
                contentDescription = null,
            )
        }
    }
}

@Composable
private fun PainterLine(
    circuitIcon: CircuitIcon,
    firstNode: Boolean,
    lastNode: Boolean,
) {
    Column(Modifier.width(16.dp)) {
        if (!firstNode) {
            VerticalCircuitLine(
                modifier = Modifier.height(4.dp).align(Alignment.CenterHorizontally),
                verticalExtensionUp = .1.dp,
                verticalExtensionDown = .1.dp,
            )
        }
        Image(
            painter = circuitIcon.painter,
            contentDescription = circuitIcon.description,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        if (!lastNode) {
            VerticalCircuitLine(
                modifier = Modifier.fillMaxHeight(),
                verticalExtensionUp = .4.dp,
                verticalExtensionDown = 0.1.dp,
            )
        }
    }
}

@Preview
@Composable
fun CircuitDisplayPreview(
    circuitsInfo: Circuits? =
        Circuits(
            JSONArray(
                "[[{\"fingerprint\":\"1499D3B81B967C47F18AAC9C1C59576E8CF4F01D\",\"ipAddrs\":[\"87.106.135.148\",\"2a01:239:319:100::1\"],\"isBridge\":false,\"bridgeType\":\"\",\"regionCode\":\"\"},{\"fingerprint\":\"CEB8E1650F4DC408F8178EAE4D0D0238BC4CCE43\",\"ipAddrs\":[\"188.165.0.43\"],\"isBridge\":false,\"bridgeType\":\"\",\"regionCode\":\"\"},{\"fingerprint\":\"76F8A367B368ACE147A81E5F976A29647F1CA6BF\",\"ipAddrs\":[\"192.42.116.44\",\"2001:67c:e60:c0c:192:42:116:44\"],\"isBridge\":false,\"bridgeType\":\"\",\"regionCode\":\"\"}],[{\"fingerprint\":\"C3F7F3E1E32A64B22B2F0734E7C7A312F993D102\",\"ipAddrs\":[\"65.108.72.156\",\"2a01:4f9:6b:48a3::1\"],\"isBridge\":false,\"bridgeType\":\"\",\"regionCode\":\"\"},{\"fingerprint\":\"BCB41A4BAE884CF70CD3117CBC824A8AA6B23019\",\"ipAddrs\":[\"79.117.124.115\"],\"isBridge\":false,\"bridgeType\":\"\",\"regionCode\":\"\"},{\"fingerprint\":\"76F8A367B368ACE147A81E5F976A29647F1CA6BF\",\"ipAddrs\":[\"192.42.116.44\",\"2001:67c:e60:c0c:192:42:116:44\"],\"isBridge\":false,\"bridgeType\":\"\",\"regionCode\":\"\"}]]",
            ), // TODO all the different variations of the circuit display to show in the preview
        ),
) {
    FirefoxTheme(theme = Theme.Private) {
        CircuitDisplay(
            modifier = Modifier.background(color = MaterialTheme.colorScheme.surfaceBright),
            circuitsInfo = circuitsInfo,
            websiteUrl = "http://startpagel6srwcjlue4zgq3zevrujfaow726kjytqbbjyrswwmjzcqd.onion/sp/search?q=asdf",
            onNewCircuitClick = {},
        )
    }
}
