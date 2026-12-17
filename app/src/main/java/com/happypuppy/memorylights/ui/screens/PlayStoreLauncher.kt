package com.happypuppy.memorylights.ui.screens

import android.content.ActivityNotFoundException

internal fun openPlayStore(
    packageName: String,
    launchUri: (String) -> Unit,
    onUnavailable: () -> Unit,
) {
    try {
        launchUri("market://details?id=$packageName")
    } catch (_: ActivityNotFoundException) {
        try {
            launchUri("https://play.google.com/store/apps/details?id=$packageName")
        } catch (_: ActivityNotFoundException) {
            onUnavailable()
        }
    }
}
