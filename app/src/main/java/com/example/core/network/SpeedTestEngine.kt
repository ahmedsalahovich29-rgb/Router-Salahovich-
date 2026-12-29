package com.example.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

data class SpeedTestProgress(
    val stage: String, // ping, download, upload, done, error
    val currentMbps: Double = 0.0,
    val progress: Float = 0f,
    val pingMs: Double = 0.0,
    val jitterMs: Double = 0.0,
    val packetLossPct: Double = 0.0,
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val stabilityScore: Int = 0,
    val errorMessage: String? = null
)

/**
 * Performs real HTTPS speed, ping, jitter, and packet-loss measurements against Cloudflare's
 * public speed test endpoint. Reports honest errors when offline; never fabricates numbers.
 */
class SpeedTestEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun runTest(onProgress: (SpeedTestProgress) -> Unit): Result<SpeedTestProgress> =
        withContext(Dispatchers.IO) {
            runCatching {
                onProgress(SpeedTestProgress(stage = "ping", progress = 0.08f))
                val pingSamples = mutableListOf<Double>()
                var failedPings = 0
                val totalPings = 5
                for (i in 0 until totalPings) {
                    val startNs = System.nanoTime()
                    val ok = runCatching {
                        val req = Request.Builder()
                            .url("https://speed.cloudflare.com/cdn-cgi/trace")
                            .header("Cache-Control", "no-store")
                            .build()
                        client.newCall(req).execute().use { res -> res.isSuccessful }
                    }.getOrDefault(false)
                    if (ok) {
                        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
                        pingSamples.add(elapsedMs)
                    } else {
                        failedPings++
                    }
                    onProgress(
                        SpeedTestProgress(
                            stage = "ping",
                            progress = 0.08f + (i + 1) * 0.03f,
                            pingMs = pingSamples.averageOrZero()
                        )
                    )
                }

                if (pingSamples.isEmpty()) {
                    throw IllegalStateException("No internet connectivity detected during ping test.")
                }

                val avgPing = pingSamples.average()
                val jitter = if (pingSamples.size > 1) {
                    pingSamples.zipWithNext { a, b -> abs(a - b) }.average()
                } else 0.0
                val packetLossPct = (failedPings.toDouble() / totalPings) * 100.0

                // Download 5MB payload
                onProgress(
                    SpeedTestProgress(
                        stage = "download",
                        progress = 0.25f,
                        pingMs = avgPing,
                        jitterMs = jitter,
                        packetLossPct = packetLossPct
                    )
                )
                val dlTargetBytes = 5_000_000L
                val dlStartNs = System.nanoTime()
                var dlTotalBytes = 0L
                val dlReq = Request.Builder()
                    .url("https://speed.cloudflare.com/__down?bytes=$dlTargetBytes")
                    .header("Cache-Control", "no-store")
                    .build()
                client.newCall(dlReq).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Download server returned HTTP ${response.code}")
                    }
                    val stream = response.body?.byteStream()
                        ?: throw IllegalStateException("Empty download response")
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    var lastEmit = System.nanoTime()
                    while (stream.read(buffer).also { read = it } != -1) {
                        dlTotalBytes += read
                        val now = System.nanoTime()
                        if (now - lastEmit > 120_000_000L) {
                            val sec = ((now - dlStartNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                            val mbps = (dlTotalBytes * 8.0) / (sec * 1_000_000.0)
                            val frac = (dlTotalBytes.toFloat() / dlTargetBytes).coerceIn(0f, 1f)
                            onProgress(
                                SpeedTestProgress(
                                    stage = "download",
                                    currentMbps = mbps,
                                    progress = 0.25f + frac * 0.40f,
                                    pingMs = avgPing,
                                    jitterMs = jitter,
                                    packetLossPct = packetLossPct,
                                    downloadMbps = mbps
                                )
                            )
                            lastEmit = now
                        }
                    }
                }
                val dlSec = ((System.nanoTime() - dlStartNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                val finalDownloadMbps = (dlTotalBytes * 8.0) / (dlSec * 1_000_000.0)

                // Upload 1.5MB payload
                onProgress(
                    SpeedTestProgress(
                        stage = "upload",
                        progress = 0.68f,
                        pingMs = avgPing,
                        jitterMs = jitter,
                        packetLossPct = packetLossPct,
                        downloadMbps = finalDownloadMbps
                    )
                )
                val uploadBytes = ByteArray(1_500_000) { (it % 251).toByte() }
                val ulStartNs = System.nanoTime()
                val ulReq = Request.Builder()
                    .url("https://speed.cloudflare.com/__up")
                    .post(uploadBytes.toRequestBody("application/octet-stream".toMediaType()))
                    .build()
                client.newCall(ulReq).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Upload server returned HTTP ${response.code}")
                    }
                }
                val ulSec = ((System.nanoTime() - ulStartNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                val finalUploadMbps = (uploadBytes.size * 8.0) / (ulSec * 1_000_000.0)

                val stability = (100.0 - (packetLossPct * 2.0) - (jitter * 0.6) - ((avgPing - 25.0).coerceAtLeast(0.0) * 0.15))
                    .roundToInt()
                    .coerceIn(10, 100)

                val result = SpeedTestProgress(
                    stage = "done",
                    currentMbps = finalDownloadMbps,
                    progress = 1f,
                    pingMs = avgPing,
                    jitterMs = jitter,
                    packetLossPct = packetLossPct,
                    downloadMbps = finalDownloadMbps,
                    uploadMbps = finalUploadMbps,
                    stabilityScore = stability
                )
                onProgress(result)
                result
            }.onFailure { err ->
                onProgress(
                    SpeedTestProgress(
                        stage = "error",
                        progress = 0f,
                        errorMessage = err.localizedMessage ?: "Speed test failed"
                    )
                )
            }
        }

    private fun List<Double>.averageOrZero(): Double = if (isEmpty()) 0.0 else average()
}
