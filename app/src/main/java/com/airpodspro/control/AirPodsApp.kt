package com.airpodspro.control

import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Log
import org.lsposed.hiddenapibypass.HiddenApiBypass

class AirPodsApp : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                HiddenApiBypass.addHiddenApiExemptions(
                    "Landroid/bluetooth/BluetoothDevice;",
                    "Landroid/bluetooth/BluetoothSocket;"
                )
            }.onFailure { err ->
                Log.w("AirPodsApp", "HiddenApiBypass init warning: ${err.message}")
            }
        }
    }
}
