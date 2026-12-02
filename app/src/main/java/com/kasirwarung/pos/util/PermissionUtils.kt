package com.kasirwarung.pos.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Helper izin runtime yang kompatibel mundur dari Android 7 (API 24) hingga Android 15 (API 35).
 */
object PermissionUtils {

    fun cameraPermission(): String = Manifest.permission.CAMERA

    /**
     * Mengembalikan daftar izin Bluetooth sesuai versi Android perangkat:
     * - Android 12+ (API 31+): BLUETOOTH_CONNECT & BLUETOOTH_SCAN
     * - Android 7–11 (API 24–30): BLUETOOTH, BLUETOOTH_ADMIN, ACCESS_FINE_LOCATION
     */
    fun requiredBluetoothPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    fun hasCameraPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasBluetoothPermissions(context: Context): Boolean {
        return requiredBluetoothPermissions().all { permission ->
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}
