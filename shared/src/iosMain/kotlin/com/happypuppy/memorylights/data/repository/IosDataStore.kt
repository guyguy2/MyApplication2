package com.happypuppy.memorylights.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.happypuppy.memorylights.platform.CustomSoundStorage
import com.happypuppy.memorylights.platform.logW
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
private fun iosDocumentsDirectory(): String {
    val dir = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(dir?.path) { "Unable to resolve iOS Documents directory" }
}

@OptIn(ExperimentalForeignApi::class)
fun createIosDataStore(name: String): DataStore<Preferences> {
    val filePath = "${iosDocumentsDirectory()}/$name.preferences_pb"
    return PreferenceDataStoreFactory.createWithPath(
        produceFile = { filePath.toPath() }
    )
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosCustomSoundStorage : CustomSoundStorage {

    companion object {
        private const val TAG = "IosCustomSoundStorage"
    }

    private val customDirUrl: NSURL by lazy {
        val fm = NSFileManager.defaultManager
        val appSupport = fm.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )
        val basePath = appSupport?.path ?: iosDocumentsDirectory()
        val dirPath = "$basePath/${CustomSoundRepository.CUSTOM_SOUNDS_DIR_NAME}"
        val dirUrl = NSURL.fileURLWithPath(dirPath, isDirectory = true)
        fm.createDirectoryAtURL(
            url = dirUrl,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        // Mirror Android backup_rules exclusion of custom_sounds/ on iCloud backup.
        val excluded = dirUrl.setResourceValue(
            value = true,
            forKey = NSURLIsExcludedFromBackupKey,
            error = null,
        )
        if (!excluded) {
            logW(TAG, "Failed to exclude custom_sounds directory from iCloud backup")
        }
        dirUrl
    }

    private fun pathFor(fileName: String): String {
        val base = requireNotNull(customDirUrl.path) { "Invalid custom_sounds path" }
        return "$base/$fileName"
    }

    override fun existsAndValid(fileName: String): Boolean {
        val bytes = readBytes(fileName) ?: return false
        return bytes.size > 44
    }

    override fun readBytes(fileName: String): ByteArray? {
        val path = pathFor(fileName)
        val data = NSData.dataWithContentsOfFile(path) ?: return null
        val size = data.length.toInt()
        if (size <= 44) return null
        val out = ByteArray(size)
        val src = data.bytes ?: return null
        out.usePinned { pinned ->
            memcpy(pinned.addressOf(0), src, data.length)
        }
        return out
    }

    override fun writeAtomic(fileName: String, bytes: ByteArray): String {
        val path = pathFor(fileName)
        val data = bytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
        data.writeToFile(path, atomically = true)
        NSURL.fileURLWithPath(path).setResourceValue(
            value = true,
            forKey = NSURLIsExcludedFromBackupKey,
            error = null,
        )
        return path
    }

    override fun delete(fileName: String): Boolean {
        val path = pathFor(fileName)
        val fm = NSFileManager.defaultManager
        if (!fm.fileExistsAtPath(path)) return true
        return fm.removeItemAtPath(path, error = null)
    }

    override fun getExistingPath(fileName: String): String? {
        val path = pathFor(fileName)
        val data = NSData.dataWithContentsOfFile(path) ?: return null
        return if (data.length.toInt() > 44) path else null
    }
}
