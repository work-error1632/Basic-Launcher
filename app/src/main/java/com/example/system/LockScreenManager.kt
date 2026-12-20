package com.example.system

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.example.R

class LockScreenManager(private val context: Context) {

    private val devicePolicyManager: DevicePolicyManager? =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager

    val adminComponent: ComponentName =
        ComponentName(context, StillDeviceAdminReceiver::class.java)

    fun isAdminActive(): Boolean = try {
        devicePolicyManager?.isAdminActive(adminComponent) == true
    } catch (_: SecurityException) {
        false
    }

    /**
     * Attempts to lock the screen via DevicePolicyManager.
     * Returns true if locked, false if Device Admin permission is not active.
     */
    fun lockNow(): Boolean {
        val dpm = devicePolicyManager ?: return false
        if (!isAdminActive()) return false
        return try {
            dpm.lockNow()
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun buildActivationIntent(): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                context.getString(R.string.device_admin_description)
            )
        }
    }

    fun deactivateAdmin(): Boolean {
        val dpm = devicePolicyManager ?: return false
        if (!isAdminActive()) return false
        return try {
            dpm.removeActiveAdmin(adminComponent)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun openDeviceAdminSettings() {
        val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // Fallback to general settings if security settings unavailable
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
