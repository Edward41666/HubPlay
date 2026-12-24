package com.anon.hubplay.data

data class DefaultShortcut(val title: String, val url: String)

val DEFAULT_SHORTCUTS = listOf(
    DefaultShortcut("Pluto TV", "https://pluto.tv/br/"),
    DefaultShortcut("Crunchyroll", "https://www.crunchyroll.com/pt-br"),
    DefaultShortcut("MANGA Plus", "https://mangaplus.shueisha.co.jp/"),
    DefaultShortcut("WEBTOON", "https://www.webtoons.com/pt-br/"),
    DefaultShortcut("Muse Asia (YouTube)", "https://www.youtube.com/@MuseAsia"),
    DefaultShortcut("Ani-One (YouTube)", "https://www.youtube.com/@AniOneAsia")
)

/**
 * Domínios oficiais permitidos no WebView (tela cheia e mídia protegida/Widevine).
 * Inclui os domínios dos atalhos e subdomínios de autenticação/CDN usados por eles.
 */
private val OFFICIAL_DOMAINS = listOf(
    "pluto.tv",
    "crunchyroll.com",
    "mangaplus.shueisha.co.jp",
    "webtoons.com",
    "youtube.com",
    "youtu.be",
    "youtube-nocookie.com",
    "googlevideo.com",
    "ytimg.com",
    "ggpht.com",
    "googleusercontent.com",
    "google.com",
    "googleapis.com",
    "googlesyndication.com",
    "doubleclick.net",
    "gstatic.com",
    "plutotv.com",
    "crunchyrollsvc.com",
    "tapas.io",
    "tapasmedia.co"
)

fun isOfficialDomain(host: String?): Boolean {
    if (host.isNullOrBlank()) return false
    val normalized = host.lowercase().trimEnd('.')
    return OFFICIAL_DOMAINS.any { domain ->
        normalized == domain || normalized.endsWith(".$domain")
    }
}
