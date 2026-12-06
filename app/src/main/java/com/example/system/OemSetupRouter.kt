package com.example.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.net.toUri
import com.example.model.OemDeviceProfile

data class OemActionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val buttonLabel: String
)

class OemSetupRouter(private val context: Context) {

    fun actionsFor(profile: OemDeviceProfile): List<OemActionItem> = when (profile) {
        OemDeviceProfile.XIAOMI -> listOf(
            OemActionItem(
                id = "xiaomi_autostart",
                title = "MIUI / HyperOS Autostart",
                subtitle = "Allow Expressive Dynamic Island to start cleanly after reboot.",
                buttonLabel = "Autostart"
            ),
            OemActionItem(
                id = "xiaomi_battery",
                title = "Battery Saver → No Restrictions",
                subtitle = "Prevents MIUI PowerKeeper from suspending live music & notifications.",
                buttonLabel = "Battery"
            ),
            OemActionItem(
                id = "xiaomi_popup",
                title = "Display Pop-up Windows in Background",
                subtitle = "Required on MIUI 14 / HyperOS for smooth status-bar overlay cards.",
                buttonLabel = "Permissions"
            )
        )
        OemDeviceProfile.OPPO_ONEPLUS -> listOf(
            OemActionItem(
                id = "oppo_autolaunch",
                title = "ColorOS / OxygenOS Auto-Launch",
                subtitle = "Enable auto-launch so Aqua Dynamics cards stay responsive.",
                buttonLabel = "Auto-Launch"
            ),
            OemActionItem(
                id = "oppo_battery",
                title = "Allow Background Activity",
                subtitle = "Set Battery usage to Unrestricted / Allow background activity.",
                buttonLabel = "Battery"
            ),
            OemActionItem(
                id = "oppo_app_info",
                title = "Lock in Recent Apps",
                subtitle = "Open App Info and lock the app card in Recents to keep services alive.",
                buttonLabel = "App Info"
            )
        )
        OemDeviceProfile.VIVO_IQOO -> listOf(
            OemActionItem(
                id = "vivo_bg_power",
                title = "High Background Power Consumption",
                subtitle = "Whitelist Expressive Dynamic Island in OriginOS / iManager power rules.",
                buttonLabel = "Power List"
            ),
            OemActionItem(
                id = "vivo_autostart",
                title = "OriginOS / FuntouchOS Autostart",
                subtitle = "Enable Autostart & Floating Window permission in iManager.",
                buttonLabel = "iManager"
            ),
            OemActionItem(
                id = "vivo_app_info",
                title = "Floating Window & App Info",
                subtitle = "Verify Display over other apps and Unrestricted battery.",
                buttonLabel = "App Info"
            )
        )
        OemDeviceProfile.GENERIC_ANDROID -> listOf(
            OemActionItem(
                id = "stock_battery",
                title = "Unrestricted Battery Usage",
                subtitle = "Allow Expressive Dynamic Island to sync media & notifications without delay.",
                buttonLabel = "Battery"
            ),
            OemActionItem(
                id = "stock_app_info",
                title = "App Details & Permissions",
                subtitle = "Review granted permissions or enable Restricted Settings if needed.",
                buttonLabel = "App Info"
            )
        )
    }

    fun launchAction(actionId: String): Boolean {
        val candidates: List<Intent> = when (actionId) {
            "xiaomi_autostart" -> listOf(
                Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
                Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", context.packageName)
            )
            "xiaomi_battery" -> listOf(
                Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"))
                    .putExtra("package_name", context.packageName)
                    .putExtra("package_label", "Expressive Dynamic Island"),
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            )
            "xiaomi_popup" -> listOf(
                Intent("miui.intent.action.APP_PERM_EDITOR")
                    .setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                    .putExtra("extra_pkgname", context.packageName)
            )
            "oppo_autolaunch" -> listOf(
                Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
                Intent().setComponent(ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")),
                Intent().setComponent(ComponentName("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"))
            )
            "oppo_battery" -> listOf(
                Intent().setComponent(ComponentName("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerControlActivity")),
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            )
            "vivo_bg_power" -> listOf(
                Intent().setComponent(ComponentName("com.vivo.abe", "com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity")),
                Intent().setComponent(ComponentName("com.iqoo.powersaving", "com.iqoo.powersaving.PowerSavingManagerActivity")),
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            )
            "vivo_autostart" -> listOf(
                Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")),
                Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"))
            )
            "stock_battery" -> listOf(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            )
            else -> emptyList()
        } + listOf(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
        )

        for (candidate in candidates) {
            candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(candidate); true }.getOrDefault(false)) {
                return true
            }
        }
        return false
    }
}
