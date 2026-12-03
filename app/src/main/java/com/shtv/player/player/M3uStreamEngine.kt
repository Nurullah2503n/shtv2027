package com.shtv.player.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object M3uStreamEngine {

    private const val VLC_UA = "VLC/3.0.20 LibVLC/3.0.20"
    private const val LAVF_UA = "Lavf/58.76.100"

    @OptIn(UnstableApi::class)
    fun createExoPlayer(
        context: Context,
        streamUrl: String? = null,
        customUserAgent: String? = null,
        customReferrer: String? = null,
        attempt: Int = 0
    ): ExoPlayer {
        val headers = mutableMapOf(
            "Accept" to "*/*",
            "Accept-Language" to "tr-TR,tr;q=0.9,en-US;q=0.8,en;q=0.7",
            "Connection" to "keep-alive"
        )

        val effectiveRef = when {
            !customReferrer.isNullOrBlank() -> customReferrer.trim()
            !streamUrl.isNullOrBlank() -> deriveOrigin(streamUrl)
            else -> null
        }

        if (!effectiveRef.isNullOrBlank()) {
            headers["Referer"] = effectiveRef
            headers["Origin"] = effectiveRef.removeSuffix("/")
        }

        val effectiveUa = when {
            !customUserAgent.isNullOrBlank() -> customUserAgent.trim()
            attempt % 2 == 1 -> LAVF_UA
            else -> VLC_UA
        }

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(effectiveUa)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)
            .setDefaultRequestProperties(headers)

        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setTsExtractorFlags(
                DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                    DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS
            )

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                2_500,
                15_000,
                1_200,
                2_000
            )
            .build()

        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory))
            .setLoadControl(loadControl)
            .build()
    }

    private fun deriveOrigin(rawUrl: String): String? {
        return try {
            val uri = Uri.parse(rawUrl.trim())
            val scheme = uri.scheme
            val host = uri.host
            if (!scheme.isNullOrBlank() && !host.isNullOrBlank()) {
                val portPart = if (uri.port != -1) ":${uri.port}" else ""
                "$scheme://$host$portPart/"
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun resolvePlayableUrl(
        rawUrl: String,
        customUserAgent: String? = null,
        customReferrer: String? = null
    ): String = withContext(Dispatchers.IO) {
        var currentUrl = rawUrl.trim()
        if (!currentUrl.startsWith("http://", ignoreCase = true) &&
            !currentUrl.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext currentUrl
        }

        repeat(2) {
            val lower = currentUrl.lowercase()
            val mightBePlaylist = lower.endsWith(".m3u") ||
                lower.endsWith(".m3u8") ||
                ".m3u?" in lower ||
                ".m3u8?" in lower ||
                "type=m3u" in lower

            if (!mightBePlaylist) return@withContext currentUrl

            try {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", customUserAgent?.takeIf { it.isNotBlank() } ?: VLC_UA)
                    val ref = customReferrer?.takeIf { it.isNotBlank() } ?: deriveOrigin(currentUrl)
                    if (!ref.isNullOrBlank()) {
                        setRequestProperty("Referer", ref)
                    }
                }
                if (conn.responseCode !in 200..299) return@withContext currentUrl

                val contentType = conn.contentType?.lowercase().orEmpty()
                val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val trimmed = text.trim()
                val trimmedLower = trimmed.lowercase()

                if ("text/html" in contentType || trimmedLower.startsWith("<!doctype html") || trimmedLower.startsWith("<html")) {
                    return@withContext currentUrl
                }

                if (trimmed.startsWith("#EXTM3U") || trimmed.contains("#EXTINF:")) {
                    val nextStream = trimmed.lines()
                        .map { it.trim() }
                        .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }

                    if (!nextStream.isNullOrBlank()) {
                        currentUrl = if (nextStream.startsWith("http://", true) || nextStream.startsWith("https://", true)) {
                            nextStream
                        } else {
                            URL(URL(currentUrl), nextStream).toString()
                        }
                        return@repeat
                    }
                }

                return@withContext currentUrl
            } catch (_: Exception) {
                return@withContext currentUrl
            }
        }
        currentUrl
    }

    fun buildMediaItem(url: String, attempt: Int): Media3Item {
        val clean = url.trim()
        val lower = clean.lowercase()
        val builder = Media3Item.Builder().setUri(clean)

        val mimeType = when (attempt) {
            1 -> MimeTypes.APPLICATION_M3U8
            2 -> MimeTypes.VIDEO_MP2T
            else -> when {
                ".m3u8" in lower || "m3u8" in lower -> MimeTypes.APPLICATION_M3U8
                lower.endsWith(".ts") || ".ts?" in lower -> MimeTypes.VIDEO_MP2T
                else -> null
            }
        }
        if (mimeType != null) {
            builder.setMimeType(mimeType)
        }
        return builder.build()
    }
}
