package com.happypuppy.memorylights.platform

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.time.LocalDate

actual fun logD(tag: String, message: String) {
    Log.d(tag, message)
}

actual fun logW(tag: String, message: String, throwable: Throwable?) {
    if (throwable != null) Log.w(tag, message, throwable) else Log.w(tag, message)
}

actual fun logE(tag: String, message: String, throwable: Throwable?) {
    if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
}

actual fun currentEpochDay(): Long = LocalDate.now().toEpochDay()

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun currentPlatformStore(): PlatformStore = PlatformStore.GOOGLE_PLAY

fun isAndroidReducedMotionEnabled(context: Context): Boolean = try {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f
} catch (_: Exception) {
    false
}

@Composable
actual fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) { isAndroidReducedMotionEnabled(context) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
actual fun rememberMicrophonePermissionController(): MicrophonePermissionController {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val hasMicrophone = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
    }

    var pendingOnGranted by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingOnDeniedSettings by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val onGranted = pendingOnGranted
        val onDenied = pendingOnDeniedSettings
        pendingOnGranted = null
        pendingOnDeniedSettings = null
        if (granted) {
            onGranted?.invoke()
        } else {
            onDenied?.invoke()
        }
    }

    return remember(context, activity, hasMicrophone, permissionLauncher) {
        object : MicrophonePermissionController {
            override val hasMicrophone: Boolean = hasMicrophone

            override fun requestOrProceed(
                onGranted: () -> Unit,
                onShowRationale: () -> Unit,
                onShowDeniedSettings: () -> Unit,
            ) {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    onGranted()
                    return
                }
                val shouldShowRationale = activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.RECORD_AUDIO,
                    )
                if (shouldShowRationale) {
                    onShowRationale()
                } else {
                    launchPermissionRequest(onGranted, onShowDeniedSettings)
                }
            }

            override fun launchPermissionRequest(
                onGranted: () -> Unit,
                onDenied: () -> Unit,
            ) {
                pendingOnGranted = onGranted
                pendingOnDeniedSettings = onDenied
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }

            override fun openAppSettings(): Boolean {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return try {
                    context.startActivity(intent)
                    true
                } catch (_: ActivityNotFoundException) {
                    false
                }
            }
        }
    }
}

class AndroidCustomSoundStorage(
    private val customSoundsDir: File,
) : CustomSoundStorage {
    override fun existsAndValid(fileName: String): Boolean {
        val file = File(customSoundsDir, fileName)
        return file.isFile && file.length() > 44L
    }

    override fun readBytes(fileName: String): ByteArray? {
        val file = File(customSoundsDir, fileName)
        return if (file.isFile && file.length() > 44L) file.readBytes() else null
    }

    override fun writeAtomic(fileName: String, bytes: ByteArray): String {
        if (!customSoundsDir.exists()) {
            customSoundsDir.mkdirs()
        }
        val targetFile = File(customSoundsDir, fileName)
        val tempFile = File(customSoundsDir, "$fileName.tmp")
        tempFile.writeBytes(bytes)
        if (!tempFile.renameTo(targetFile)) {
            targetFile.writeBytes(bytes)
            tempFile.delete()
        }
        return targetFile.absolutePath
    }

    override fun delete(fileName: String): Boolean {
        val file = File(customSoundsDir, fileName)
        return !file.exists() || file.delete()
    }

    override fun getExistingPath(fileName: String): String? {
        val file = File(customSoundsDir, fileName)
        return if (file.isFile && file.length() > 44L) file.absolutePath else null
    }
}
