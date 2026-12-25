package com.dado.prezzicarburante.data.map

import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield

object MapPrivacyCheck {
    @JvmStatic
    fun main(args: Array<String>) {
        checkStorage(File(args.single()))
        runBlocking {
            withTimeout(5_000) {
                checkSetup()
                checkFailures()
                checkCancellationAndConcurrency()
            }
        }
        println("Offline map privacy checks passed for storage, ordering, failures, timeout and cancellation.")
    }

    private fun checkStorage(parent: File) {
        val root = Files.createTempDirectory(parent.toPath(), "map-").toFile()
        val files = root.resolve("files").apply { check(mkdir()) }
        val cache = root.resolve("cache").apply { check(mkdir()) }
        val noBackup = root.resolve("no-backup").apply { check(mkdir()) }
        val storage = MapStorage(files, cache, noBackup)
        storage.verify()
        val expected = noBackup.resolve("maplibre")
        check(expected.isDirectory)
        check(storage.matches(expected.absolutePath, cache.absolutePath))
        check(!storage.matches(files.absolutePath, cache.absolutePath))
        check(!storage.matches(expected.absolutePath, files.absolutePath))
        check(!storage.matches(expected.absolutePath + "-other", cache.absolutePath))
        val db = expected.resolve("mbgl-offline.db")
        check(db.createNewFile())
        storage.verify()
        check(db.isFile)

        fun blocked(candidate: MapStorage) {
            try {
                candidate.verify()
            } catch (_: IllegalStateException) {
                return
            }
            error("Unexpected map storage accepted")
        }

        for (name in listOf("mbgl-cache.db", "mbgl-cache.db-wal", "mbgl-offline.db", "mbgl-offline.db-shm")) {
            val other = root.resolve("test-$name").apply { check(mkdir()) }
            val misplaced = other.resolve(name)
            check(misplaced.createNewFile())
            blocked(MapStorage(other, cache, noBackup))
            blocked(MapStorage(files, other, noBackup))
            check(misplaced.isFile)
        }
        val invalidRoot = root.resolve("invalid").apply { check(mkdir()) }
        check(invalidRoot.resolve("maplibre").createNewFile())
        blocked(MapStorage(files, cache, invalidRoot))
        check(expected.resolve("mbgl-offline.db-journal").mkdir())
        blocked(storage)
    }

    private suspend fun checkSetup() {
        val sdk = FakeSdk()
        val guard = MapPrivacyGuard()
        check(!guard.prepare(false, sdk))
        check(sdk.steps.isEmpty())
        check(guard.prepare(true, sdk))
        val order = listOf("logger", "instance", "storage", "init", "http", "storage", "regions", "zero", "storage", "journal")
        check(sdk.steps == order)
        sdk.steps.clear()
        check(guard.prepare(true, sdk))
        check(sdk.steps == order - "init")
        sdk.steps.clear()
        check(!guard.prepare(false, sdk))
        check(sdk.steps.isEmpty())
    }

    private suspend fun checkFailures() {
        val early = FakeSdk().apply { initialized = true }
        check(!MapPrivacyGuard().prepare(true, early))
        check("init" !in early.steps)
        for (pass in 1..3) {
            val sdk = FakeSdk(failStorageOn = pass)
            check(!MapPrivacyGuard().prepare(true, sdk))
            check(sdk.steps.last() == "storage")
            check(sdk.steps.count { it == "storage" } == pass)
        }
        for (failure in listOf("logger", "init", "http", "regions", "zero", "journal")) {
            val sdk = FakeSdk(failAt = failure)
            check(!MapPrivacyGuard().prepare(true, sdk))
            check(sdk.steps.last() == failure)
        }
        val stalled = FakeSdk(failAt = "stall")
        check(!MapPrivacyGuard(timeoutMillis = 100).prepare(true, stalled))
        check(stalled.steps.last() == "regions")
    }

    private suspend fun checkCancellationAndConcurrency() = kotlinx.coroutines.coroutineScope {
        val guard = MapPrivacyGuard()
        val sdk = FakeSdk(failAt = "stall")
        val first = async { guard.prepare(true, sdk) }
        sdk.started.await()
        val second = async { guard.prepare(true, sdk) }
        yield()
        check(sdk.steps.count { it == "logger" } == 1)
        first.cancelAndJoin()
        check(first.isCancelled)
        check(second.await())
        check(sdk.steps.count { it == "init" } == 1)
        check(sdk.steps.count { it == "zero" } == 1)
    }

    internal class FakeSdk(
        private val failAt: String = "",
        private val failStorageOn: Int = 0,
    ) : MapPrivacySteps {
        val steps = mutableListOf<String>()
        val started = CompletableDeferred<Unit>()
        var initialized = false

        override fun silenceLogger() {
            steps += "logger"
            check(failAt != "logger")
        }

        override fun hasInstance(): Boolean {
            steps += "instance"
            return initialized
        }

        override suspend fun verifyStorage() {
            steps += "storage"
            if (steps.count { it == "storage" } == failStorageOn) throw IOException()
        }

        override fun initialize() {
            steps += "init"
            if (failAt == "init") throw UnsatisfiedLinkError()
            initialized = true
        }

        override fun blockHttpAndLogs() {
            steps += "http"
            check(failAt != "http")
        }

        override suspend fun offlineRegionsEmpty(): Boolean {
            steps += "regions"
            if (failAt == "stall" && started.complete(Unit)) awaitCancellation()
            return failAt != "regions"
        }

        override suspend fun disableAmbientCache(): Boolean {
            steps += "zero"
            return failAt != "zero"
        }

        override fun disableJournal(): Boolean {
            steps += "journal"
            return failAt != "journal"
        }
    }
}
