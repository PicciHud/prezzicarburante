package com.dado.prezzicarburante.data.map

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

internal class MapStorage(
    private val files: File,
    private val cache: File,
    private val noBackup: File,
) {
    val directory = noBackup.resolve("maplibre")

    // Use positive absence checks. An inaccessible path is not evidence that the file is absent.
    fun verify() {
        for (root in listOf(files, cache, noBackup)) {
            check(Files.isDirectory(root.toPath(), NOFOLLOW_LINKS))
            for (name in databaseFiles) {
                check(Files.notExists(root.resolve(name).toPath(), NOFOLLOW_LINKS))
            }
        }
        val path = directory.toPath()
        if (Files.notExists(path, NOFOLLOW_LINKS)) Files.createDirectory(path)
        check(Files.isDirectory(path, NOFOLLOW_LINKS) && Files.isWritable(path))
        for (name in databaseFiles) {
            val file = path.resolve(name)
            if (!Files.notExists(file, NOFOLLOW_LINKS)) {
                check(name.startsWith("mbgl-offline.db") && Files.isRegularFile(file, NOFOLLOW_LINKS))
            }
        }
    }

    fun matches(resourcesPath: String, internalCachePath: String): Boolean =
        resourcesPath == directory.absolutePath && internalCachePath == cache.absolutePath

    private companion object {
        val databaseFiles = listOf("mbgl-offline.db", "mbgl-cache.db").flatMap { name ->
            listOf(name, "$name-journal", "$name-wal", "$name-shm")
        }
    }
}

internal interface MapPrivacySteps {
    fun silenceLogger()
    suspend fun verifyStorage()
    fun hasInstance(): Boolean
    fun initialize()
    fun blockHttpAndLogs()
    suspend fun offlineRegionsEmpty(): Boolean
    suspend fun disableAmbientCache(): Boolean
    fun disableJournal(): Boolean
}

// The SDK is process-wide. Serialize setup and recheck all controls on each entry.
internal class MapPrivacyGuard(private val timeoutMillis: Long = 10_000) {
    private val mutex = Mutex()
    private var initializedHere = false

    suspend fun prepare(noticeAccepted: Boolean, sdk: MapPrivacySteps): Boolean {
        if (!noticeAccepted) return false
        return try {
            withTimeoutOrNull(timeoutMillis) {
                mutex.withLock {
                    sdk.silenceLogger()
                    if (sdk.hasInstance() != initializedHere) return@withLock false
                    sdk.verifyStorage()
                    if (!initializedHere) {
                        sdk.initialize()
                        initializedHere = true
                    }
                    sdk.blockHttpAndLogs()
                    // OfflineManager may remove a legacy database on first access.
                    sdk.verifyStorage()
                    if (!sdk.offlineRegionsEmpty() || !sdk.disableAmbientCache()) return@withLock false
                    sdk.verifyStorage()
                    sdk.disableJournal()
                }
            } == true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            false
        } catch (_: RuntimeException) {
            false
        } catch (_: LinkageError) {
            false
        }
    }
}
