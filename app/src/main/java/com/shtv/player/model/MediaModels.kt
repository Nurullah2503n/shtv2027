package com.shtv.player.model

enum class MainSection(val title: String) {
    LIVE_TV("Canlı TV"),
    MOVIES("Filmler"),
    SERIES("Diziler"),
    FAVORITES("Favoriler"),
    RECENTS("Son İzlenenler")
}

enum class AspectMode(val label: String) {
    FIT("Sığdır"),
    FILL("Doldur"),
    ZOOM("Yakınlaştır")
}

data class MediaItem(
    val id: String,
    val number: Int,
    val title: String,
    val group: String,
    val section: MainSection,
    val streamUrl: String,
    val logoUrl: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null
)
