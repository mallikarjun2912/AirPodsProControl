package com.airpodspro.control.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airpodspro.control.service.AirPodsForegroundService
import com.airpodspro.control.state.AirPodsRepository
import com.airpodspro.control.ui.theme.AirPodsTheme

class MainActivity : ComponentActivity() {

    private var hasPermissions by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermissions = results.values.all { it }
        if (hasPermissions) {
            AirPodsForegroundService.start(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AirPodsRepository.initialize(this)
        hasPermissions = checkRequiredPermissions()
        if (hasPermissions) {
            AirPodsForegroundService.start(this)
        }

        setContent {
            AirPodsTheme {
                val state by AirPodsRepository.state.collectAsStateWithLifecycle()
                MainScreen(
                    state = state,
                    hasBluetoothPermissions = hasPermissions,
                    onRequestPermissions = { permissionLauncher.launch(requiredPermissions()) },
                    onConnectClick = {
                        AirPodsForegroundService.start(this)
                        AirPodsRepository.connectAirPods()
                    },
                    onDisconnectClick = { AirPodsRepository.disconnectAirPods() },
                    onSelectMode = { AirPodsRepository.setNoiseControlMode(it) },
                    onToggleConversationalAwareness = {
                        AirPodsRepository.setConversationalAwareness(it)
                    },
                    onAdaptiveLevelChange = { AirPodsRepository.setAdaptiveNoiseLevel(it) },
                    onToggleAutoEarDetection = { AirPodsRepository.setAutoEarDetection(it) },
                    onTogglePopup = { AirPodsRepository.setPopupEnabled(it) },
                    onToggleStemBit = { AirPodsRepository.toggleStemCycleBit(it) },
                    onToggleDemoMode = { AirPodsRepository.toggleDemoMode(it) },
                    onPreviewPopup = { AirPodsRepository.launchIosPopup() }
                )
            }
        }
    }

    private fun requiredPermissions(): Array<String> = buildList {
        add(Manifest.permission.BLUETOOTH_CONNECT)
        add(Manifest.permission.BLUETOOTH_SCAN)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    private fun checkRequiredPermissions(): Boolean =
        requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
        }
}
