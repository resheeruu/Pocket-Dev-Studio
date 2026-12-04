package com.pocketdevstudio.app.device

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/**
 * What this phone actually reports, read at runtime. No device name is
 * hard-coded anywhere: the tier comes from RAM and the low-RAM flag, the
 * layout from the smallest width, and the OS range from [Build.VERSION].
 */
data class DeviceProfile(
    val manufacturer: String,
    val model: String,
    val apiLevel: Int,
    val ramMb: Long,
    val lowRamDevice: Boolean,
    val smallestWidthDp: Int,
    val tier: DeviceTier,
    val layout: LayoutClass,
    val supported: Boolean
) {
    /** One line for Settings. Truthful about what was detected, not predicted. */
    fun summary(): String {
        val ramGb = ramMb / 1024.0
        val ram = if (ramGb >= 1) String.format("%.1f GB RAM", ramGb) else "$ramMb MB RAM"
        val tierText = when (tier) {
            DeviceTier.ENTRY -> "entry tier"
            DeviceTier.MAINSTREAM -> "mainstream tier"
            DeviceTier.HIGH -> "high-performance tier"
        }
        val layoutText = when (layout) {
            LayoutClass.COMPACT -> "compact layout"
            LayoutClass.MEDIUM -> "medium layout"
            LayoutClass.EXPANDED -> "expanded layout"
        }
        return "$manufacturer $model · Android API $apiLevel · $ram · $tierText · $layoutText"
    }
}

object DeviceCapabilities {

    fun read(context: Context): DeviceProfile {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
        val ramMb = memory.totalMem / (1024L * 1024L)
        val lowRam = manager.isLowRamDevice
        val api = Build.VERSION.SDK_INT
        val width = context.resources.configuration.smallestScreenWidthDp
        return DeviceProfile(
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
            model = Build.MODEL.orEmpty(),
            apiLevel = api,
            ramMb = ramMb,
            lowRamDevice = lowRam,
            smallestWidthDp = width,
            tier = DeviceTiering.classify(ramMb, lowRam),
            layout = DeviceTiering.layoutClass(width),
            supported = DeviceTiering.isSupported(api)
        )
    }
}
