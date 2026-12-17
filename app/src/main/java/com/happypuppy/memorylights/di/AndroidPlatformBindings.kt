package com.happypuppy.memorylights.di

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.happypuppy.memorylights.platform.PlatformAppInfo
import com.happypuppy.memorylights.platform.PlatformExternalActions
import com.happypuppy.memorylights.platform.ScoreSharer
import com.happypuppy.memorylights.platform.ShareCardStrings
import com.happypuppy.memorylights.ui.screens.openPlayStore
import com.happypuppy.memorylights.ui.share.ScoreShareHelper
import com.happypuppy.memorylights.util.AppVersionInfo

class AndroidScoreSharer(
    private val context: Context,
) : ScoreSharer {
    override fun shareScore(
        level: Int,
        bestScore: Int,
        is6ButtonMode: Boolean,
        strings: ShareCardStrings,
    ) {
        ScoreShareHelper.shareScore(
            context = context,
            level = level,
            bestScore = bestScore,
            is6ButtonMode = is6ButtonMode,
        )
    }
}

class AndroidAppInfo(
    private val context: Context,
) : PlatformAppInfo {
    override val versionName: String
        get() = AppVersionInfo.getVersionName(context)

    override val versionCode: Long
        get() = AppVersionInfo.getVersionCode(context).toLongOrNull() ?: 1L

    override val fullVersionInfo: String
        get() = AppVersionInfo.getFullVersionInfo(context)
}

class AndroidExternalActions(
    private val context: Context,
) : PlatformExternalActions {
    override fun openStoreReview(): Boolean {
        var opened = true
        openPlayStore(
            packageName = context.packageName,
            launchUri = { uri ->
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, uri.toUri()).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            },
            onUnavailable = { opened = false }
        )
        return opened
    }

    override fun openUrl(url: String): Boolean {
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
