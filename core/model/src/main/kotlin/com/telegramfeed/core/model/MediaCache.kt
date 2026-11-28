package com.telegramfeed.core.model

/**
 * Metadata record for a media file downloaded from Telegram and stored on-device.
 *
 * The [MediaCache] table is managed by the cache eviction policy in `core:media`.
 * Files marked [protected_] are excluded from automatic eviction.
 *
 * @property accountId       [Account.localAccountId] that triggered the download.
 * @property telegramFileRef TDLib remote file ID used to re-download the file if
 *                           the local copy is lost.
 * @property localPath       Absolute path to the cached file on the device filesystem.
 * @property bytes           Size of the cached file in bytes.
 * @property lastAccess      Unix epoch millis when the file was last opened or served.
 *                           Updated on each access; used by the LRU eviction policy.
 * @property protected_      When true the file must not be deleted by the automatic
 *                           cache eviction policy (e.g. bookmarked message media).
 *                           The trailing underscore avoids collision with the Kotlin
 *                           `protected` keyword.
 * @property cachedAt        Unix epoch millis when the file was first written to disk.
 */
data class MediaCache(
    val accountId: String,
    val telegramFileRef: String,
    val localPath: String,
    val bytes: Long,
    val lastAccess: Long,
    val protected_: Boolean,
    val cachedAt: Long,
)
