package com.shtv.player.data

import com.shtv.player.model.MainSection
import com.shtv.player.model.MediaItem
import java.security.MessageDigest

object M3uParser {

    fun parse(rawContent: String): List<MediaItem> {
        val lines = rawContent
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lines()

        val result = mutableListOf<MediaItem>()
        var pendingTitle: String? = null
        var pendingGroup: String = "Genel"
        var pendingLogo: String? = null
        var pendingUa: String? = null
        var pendingReferer: String? = null
        var indexCounter = 1

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("#EXTVLCOPT:", ignoreCase = true)) {
                val opt = line.removePrefix("#EXTVLCOPT:").trim()
                when {
                    opt.startsWith("http-user-agent=", ignoreCase = true) -> {
                        pendingUa = opt.substringAfter("=").trim().takeIf { it.isNotEmpty() }
                    }
                    opt.startsWith("http-referrer=", ignoreCase = true) -> {
                        pendingReferer = opt.substringAfter("=").trim().takeIf { it.isNotEmpty() }
                    }
                }
                continue
            }

            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingGroup = extractAttr(line, "group-title") ?: "Genel"
                pendingLogo = extractAttr(line, "tvg-logo")
                val afterComma = line.substringAfter(",", missingDelimiterValue = "").trim()
                pendingTitle = if (afterComma.isNotEmpty()) {
                    afterComma
                } else {
                    extractAttr(line, "tvg-name") ?: "Kanal $indexCounter"
                }
                continue
            }

            if (line.startsWith("#")) continue

            if (line.startsWith("http://", ignoreCase = true) ||
                line.startsWith("https://", ignoreCase = true) ||
                line.startsWith("rtmp://", ignoreCase = true) ||
                line.startsWith("rtsp://", ignoreCase = true)
            ) {
                val title = pendingTitle ?: "Kanal $indexCounter"
                val section = detectSection(pendingGroup, title, line)
                val stableId = sha256Short("$title|$line")

                result.add(
                    MediaItem(
                        id = stableId,
                        number = indexCounter,
                        title = title,
                        group = pendingGroup,
                        section = section,
                        streamUrl = line,
                        logoUrl = pendingLogo,
                        userAgent = pendingUa,
                        referrer = pendingReferer
                    )
                )
                indexCounter++

                pendingTitle = null
                pendingGroup = "Genel"
                pendingLogo = null
                pendingUa = null
                pendingReferer = null
            }
        }

        return result
    }

    private fun extractAttr(extinfLine: String, attrName: String): String? {
        val regex = Regex("""$attrName\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE)
        return regex.find(extinfLine)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun detectSection(group: String, title: String, url: String): MainSection {
        val combined = "${group.lowercase()} ${title.lowercase()} ${url.lowercase()}"
        return when {
            listOf("dizi", "series", "season", "sezon", "bölüm", "bolum", "/series/").any { it in combined } ->
                MainSection.SERIES
            listOf("film", "movie", "vod", "sinema", "/movie/").any { it in combined } ->
                MainSection.MOVIES
            else -> MainSection.LIVE_TV
        }
    }

    private fun sha256Short(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(16)
    }
}
