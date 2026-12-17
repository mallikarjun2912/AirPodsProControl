package com.airpodspro.control.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airpodspro.control.protocol.AacpProtocol
import com.airpodspro.control.state.AirPodsUiState
import com.airpodspro.control.state.ConnectionState
import com.airpodspro.control.state.PodBattery
import com.airpodspro.control.ui.theme.AppleBlue
import com.airpodspro.control.ui.theme.AppleGreen
import com.airpodspro.control.ui.theme.AppleOrange
import com.airpodspro.control.ui.theme.AppleRed

@Composable
fun MainScreen(
    state: AirPodsUiState,
    hasBluetoothPermissions: Boolean,
    onRequestPermissions: () -> Unit,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onSelectMode: (AacpProtocol.NoiseControlMode) -> Unit,
    onToggleConversationalAwareness: (Boolean) -> Unit,
    onAdaptiveLevelChange: (Int) -> Unit,
    onToggleAutoEarDetection: (Boolean) -> Unit,
    onTogglePopup: (Boolean) -> Unit,
    onToggleStemBit: (Int) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onPreviewPopup: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HeaderSection(
                state = state,
                hasPermissions = hasBluetoothPermissions,
                onRequestPermissions = onRequestPermissions,
                onConnectClick = onConnectClick,
                onDisconnectClick = onDisconnectClick
            )

            BatteryCard(
                left = state.leftBattery,
                right = state.rightBattery,
                caseBattery = state.caseBattery
            )

            SectionTitle("NOISE CONTROL")
            NoiseControlCard(
                selectedMode = state.noiseControlMode,
                enabled = state.connectionState == ConnectionState.CONNECTED,
                onSelect = onSelectMode
            )

            SectionTitle("AUDIO & SENSORS")
            SettingsCard {
                SettingToggleRow(
                    title = "Conversation Awareness",
                    subtitle = "Lowers media volume and enhances voices when you speak",
                    checked = state.conversationalAwareness,
                    enabled = state.connectionState == ConnectionState.CONNECTED,
                    onCheckedChange = onToggleConversationalAwareness
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingToggleRow(
                    title = "Automatic Ear Detection",
                    subtitle = "Auto-pause when removed, resume when placed back in ear",
                    checked = state.autoEarDetectionEnabled,
                    enabled = true,
                    onCheckedChange = onToggleAutoEarDetection
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Adaptive Audio Filtering",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${state.adaptiveNoiseLevel}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = state.adaptiveNoiseLevel.toFloat(),
                        onValueChange = { onAdaptiveLevelChange(it.toInt()) },
                        valueRange = 0f..100f,
                        enabled = state.connectionState == ConnectionState.CONNECTED,
                        colors = SliderDefaults.colors(
                            thumbColor = AppleBlue,
                            activeTrackColor = AppleBlue
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "More Noise",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Less Noise",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            SectionTitle("PRESS AND HOLD AIRPODS")
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Noise Control Cycle Modes",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Choose at least 2 modes to cycle when squeezing the stem",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val items = listOf(
                            0x01 to "Off",
                            0x02 to "ANC",
                            0x04 to "Transp.",
                            0x08 to "Adaptive"
                        )
                        items.forEach { (bit, label) ->
                            FilterChip(
                                selected = (state.stemCycleMask and bit) != 0,
                                onClick = { onToggleStemBit(bit) },
                                enabled = state.connectionState == ConnectionState.CONNECTED,
                                label = { Text(label, maxLines = 1, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            SectionTitle("IOS POPUP & SIMULATOR")
            SettingsCard {
                SettingToggleRow(
                    title = "iOS Case-Open Popup",
                    subtitle = "Show animated bottom card when AirPods lid opens nearby",
                    checked = state.popupEnabled,
                    enabled = true,
                    onCheckedChange = onTogglePopup
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingToggleRow(
                    title = "Simulator Mode (No AirPods Needed)",
                    subtitle = "Preview battery rings, ANC toggles, and iOS popup UI",
                    checked = state.demoMode,
                    enabled = true,
                    onCheckedChange = onToggleDemoMode
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Box(modifier = Modifier.padding(16.dp)) {
                    OutlinedButton(
                        onClick = onPreviewPopup,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Preview iOS Connection Popup")
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HeaderSection(
    state: AirPodsUiState,
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(AppleBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.connectionState == ConnectionState.CONNECTED) {
                        Icons.Rounded.BluetoothConnected
                    } else {
                        Icons.Rounded.Headphones
                    },
                    contentDescription = "AirPods Pro",
                    tint = AppleBlue,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = state.deviceName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = state.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))

            if (!hasPermissions) {
                Button(
                    onClick = onRequestPermissions,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppleBlue)
                ) {
                    Text("Grant Bluetooth Permissions")
                }
            } else if (state.connectionState == ConnectionState.CONNECTED) {
                OutlinedButton(
                    onClick = onDisconnectClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Disconnect")
                }
            } else {
                Button(
                    onClick = onConnectClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppleBlue)
                ) {
                    Text(
                        if (state.connectionState == ConnectionState.CONNECTING) {
                            "Connecting..."
                        } else {
                            "Connect AirPods Pro"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BatteryCard(
    left: PodBattery,
    right: PodBattery,
    caseBattery: PodBattery
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BatteryRingItem(label = "Left", battery = left)
            BatteryRingItem(label = "Right", battery = right)
            BatteryRingItem(label = "Case", battery = caseBattery)
        }
    }
}

@Composable
fun BatteryRingItem(label: String, battery: PodBattery) {
    val percent = battery.percent
    val ringColor = when {
        percent == null -> Color.Gray.copy(alpha = 0.3f)
        percent <= 20 -> AppleRed
        percent <= 40 -> AppleOrange
        else -> AppleGreen
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                if (percent != null) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * (percent / 100f),
                        useCenter = false,
                        style = stroke
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = percent?.let { "$it%" } ?: "--",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (battery.isCharging) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Charging",
                        tint = AppleGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun NoiseControlCard(
    selectedMode: AacpProtocol.NoiseControlMode,
    enabled: Boolean,
    onSelect: (AacpProtocol.NoiseControlMode) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NoiseModePill(
                label = "Off",
                icon = Icons.Rounded.VolumeOff,
                selected = selectedMode == AacpProtocol.NoiseControlMode.OFF,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AacpProtocol.NoiseControlMode.OFF) }
            )
            NoiseModePill(
                label = "Transp.",
                icon = Icons.Rounded.Hearing,
                selected = selectedMode == AacpProtocol.NoiseControlMode.TRANSPARENCY,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AacpProtocol.NoiseControlMode.TRANSPARENCY) }
            )
            NoiseModePill(
                label = "Adaptive",
                icon = Icons.Rounded.AutoAwesome,
                selected = selectedMode == AacpProtocol.NoiseControlMode.ADAPTIVE,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AacpProtocol.NoiseControlMode.ADAPTIVE) }
            )
            NoiseModePill(
                label = "ANC",
                icon = Icons.Rounded.GraphicEq,
                selected = selectedMode == AacpProtocol.NoiseControlMode.ANC,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AacpProtocol.NoiseControlMode.ANC) }
            )
        }
    }
}

@Composable
private fun NoiseModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        selected -> AppleBlue
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val fg = when {
        selected -> Color.White
        enabled -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        content()
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AppleGreen
            )
        )
    }
}
