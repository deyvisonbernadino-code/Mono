package dev.mono.remote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.mono.remote.data.RemoteController
import dev.mono.remote.data.SpotifyDevice
import kotlinx.coroutines.launch

private val SpotifyGreen = Color(0xFF1DB954)

/**
 * "Connect to a device": lists every device Spotify Connect can see for this account and moves
 * playback to the one you tap, like the picker in the official Spotify app.
 */
@Composable
fun DevicePicker(remote: RemoteController, onDismiss: () -> Unit) {
    var devices by remember { mutableStateOf<List<SpotifyDevice>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var switchingTo by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reload) {
        loading = true
        devices = remote.listDevices()
        loading = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF1C1C1E))
                .padding(vertical = 18.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Devices, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "Connect to a device",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .pressable(onClick = { reload++ }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Refresh, "Refresh", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.size(10.dp))

            when {
                loading && devices.isEmpty() -> Box(
                    Modifier.fillMaxWidth().padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                }

                devices.isEmpty() -> Text(
                    "No devices found. Open Spotify on your phone, computer or speaker, then tap refresh.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                )

                else -> Column(
                    Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    devices.forEach { d ->
                        DeviceRow(
                            device = d,
                            busy = switchingTo == d.id,
                            onClick = {
                                if (d.isActive) { onDismiss(); return@DeviceRow }
                                switchingTo = d.id
                                failed = false
                                remote.transferPlayback(d.id) { ok ->
                                    switchingTo = null
                                    if (ok) onDismiss() else failed = true
                                }
                            },
                        )
                    }
                }
            }

            if (failed) {
                Text(
                    "Couldn't switch to that device. Make sure Spotify is open on it and try again.",
                    color = Color(0xFFFF8A80),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun DeviceRow(device: SpotifyDevice, busy: Boolean, onClick: () -> Unit) {
    val tint = if (device.isActive) SpotifyGreen else Color.White
    Row(
        Modifier
            .fillMaxWidth()
            .rowPress(onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(deviceIcon(device.type), null, tint = tint, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                device.name.ifEmpty { "Unknown device" },
                color = tint,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (device.isActive) "Playing now" else "Spotify Connect",
                color = if (device.isActive) SpotifyGreen else Color.White.copy(alpha = 0.5f),
                fontSize = 13.sp,
            )
        }
        when {
            busy -> CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            device.isActive -> Icon(Icons.Rounded.GraphicEq, null, tint = SpotifyGreen, modifier = Modifier.size(22.dp))
            else -> Unit
        }
    }
}

private fun deviceIcon(type: String): ImageVector = when (type.lowercase()) {
    "computer" -> Icons.Rounded.Computer
    "smartphone", "tablet" -> Icons.Rounded.Smartphone
    "speaker", "avr", "stb", "audiodongle", "gameconsole" -> Icons.Rounded.Speaker
    "tv", "castvideo" -> Icons.Rounded.Tv
    "castaudio" -> Icons.Rounded.Cast
    else -> Icons.Rounded.Speaker
}
