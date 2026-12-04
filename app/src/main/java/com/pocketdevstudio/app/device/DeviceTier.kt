package com.pocketdevstudio.app.device

/**
 * Hardware and window classes the app adapts to at runtime.
 *
 * Thresholds are deliberately coarse: Android reports total RAM, not usable
 * RAM, and low-RAM devices already set [android.app.ActivityManager.isLowRamDevice].
 * The tier picks budgets and warnings; it never disables a feature silently.
 */
enum class DeviceTier { ENTRY, MAINSTREAM, HIGH }

enum class LayoutClass { COMPACT, MEDIUM, EXPANDED }

object DeviceTiering {

    /** minSdk 26 in the manifest; kept here so the test suite pins it. */
    const val MIN_SUPPORTED_SDK = 26

    /** Above the current targetSdk; present so a future 35 build stays supported. */
    const val MAX_KNOWN_SDK = 35

    fun isSupported(sdkInt: Int): Boolean = sdkInt in MIN_SUPPORTED_SDK..MAX_KNOWN_SDK

    /**
     * RAM boundaries are in mebibytes as reported by ActivityManager.
     * A 4 GB phone typically reports ~3,600 MB, so the entry ceiling sits below
     * that, and the high floor above a 6 GB phone's ~5,600 MB.
     */
    fun classify(ramMb: Long, lowRamDevice: Boolean): DeviceTier = when {
        lowRamDevice || ramMb < 3_000 -> DeviceTier.ENTRY
        ramMb < 7_000 -> DeviceTier.MAINSTREAM
        else -> DeviceTier.HIGH
    }

    fun layoutClass(smallestWidthDp: Int): LayoutClass = when {
        smallestWidthDp < 600 -> LayoutClass.COMPACT
        smallestWidthDp < 840 -> LayoutClass.MEDIUM
        else -> LayoutClass.EXPANDED
    }
}
