package com.happypuppy.memorylights.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionRecordPermissionDenied
import platform.AVFAudio.AVAudioSessionRecordPermissionGranted
import platform.AVFAudio.AVAudioSessionRecordPermissionUndetermined
import platform.Foundation.NSBundle
import platform.Foundation.NSDate
import platform.Foundation.NSLog
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.localTimeZone
import platform.Foundation.secondsFromGMT
import platform.Foundation.timeIntervalSince1970
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.math.floor

actual fun logD(tag: String, message: String) {
    NSLog("D/%s: %s", tag, message)
}

actual fun logW(tag: String, message: String, throwable: Throwable?) {
    if (throwable != null) {
        NSLog("W/%s: %s (%s)", tag, message, throwable.message ?: throwable.toString())
    } else {
        NSLog("W/%s: %s", tag, message)
    }
}

actual fun logE(tag: String, message: String, throwable: Throwable?) {
    if (throwable != null) {
        NSLog("E/%s: %s (%s)", tag, message, throwable.message ?: throwable.toString())
    } else {
        NSLog("E/%s: %s", tag, message)
    }
}

actual fun currentEpochDay(): Long {
    val utcSeconds = NSDate().timeIntervalSince1970
    val localOffsetSeconds = NSTimeZone.localTimeZone.secondsFromGMT.toDouble()
    return floor((utcSeconds + localOffsetSeconds) / 86_400.0).toLong()
}

actual fun currentTimeMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun currentPlatformStore(): PlatformStore = PlatformStore.APP_STORE

@Composable
actual fun rememberReducedMotionEnabled(): Boolean =
    remember { UIAccessibilityIsReduceMotionEnabled() }

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberMicrophonePermissionController(): MicrophonePermissionController {
    return remember {
        object : MicrophonePermissionController {
            override val hasMicrophone: Boolean = true

            override fun requestOrProceed(
                onGranted: () -> Unit,
                onShowRationale: () -> Unit,
                onShowDeniedSettings: () -> Unit,
            ) {
                when (AVAudioSession.sharedInstance().recordPermission) {
                    AVAudioSessionRecordPermissionGranted -> onGranted()
                    AVAudioSessionRecordPermissionDenied -> onShowDeniedSettings()
                    AVAudioSessionRecordPermissionUndetermined -> {
                        launchPermissionRequest(onGranted = onGranted, onDenied = onShowDeniedSettings)
                    }
                    else -> onShowDeniedSettings()
                }
            }

            override fun launchPermissionRequest(
                onGranted: () -> Unit,
                onDenied: () -> Unit,
            ) {
                AVAudioSession.sharedInstance().requestRecordPermission { granted ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (granted) onGranted() else onDenied()
                    }
                }
            }

            override fun openAppSettings(): Boolean {
                val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return false
                val app = UIApplication.sharedApplication
                if (!app.canOpenURL(url)) return false
                app.openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
                return true
            }
        }
    }
}

class IosAppInfo : PlatformAppInfo {
    override val versionName: String
        get() = (NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String)
            ?.takeIf { it.isNotBlank() } ?: "1.0.0"

    override val versionCode: Long
        get() = (NSBundle.mainBundle.infoDictionary?.get("CFBundleVersion") as? String)
            ?.toLongOrNull() ?: 1L

    override val fullVersionInfo: String
        get() = "$versionName ($versionCode)"
}

class IosExternalActions : PlatformExternalActions {
    override fun openStoreReview(): Boolean {
        val activeScene = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: return false
        SKStoreReviewController.requestReviewInScene(activeScene)
        return true
    }

    override fun openUrl(url: String): Boolean {
        val nsUrl = NSURL.URLWithString(url) ?: return false
        val app = UIApplication.sharedApplication
        if (!app.canOpenURL(nsUrl)) return false
        app.openURL(nsUrl, options = emptyMap<Any?, Any?>(), completionHandler = null)
        return true
    }
}
