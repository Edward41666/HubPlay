package com.anon.hubplay.data

/** Como o item do catálogo é aberto: vídeo em streaming direto ou site oficial no WebView. */
enum class CatalogMode { STREAM, WEB }

data class CatalogItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val category: MediaCategory,
    val mode: CatalogMode,
    val url: String,
    val coverUrl: String? = null
)

private fun archiveCover(identifier: String) = "https://archive.org/services/img/$identifier"

private const val IA = "https://archive.org/download"

/**
 * Catálogo inicial embutido no app: filmes e séries em domínio público / Creative Commons,
 * episódios clássicos de anime e atalhos para os leitores oficiais de mangá e manhwa.
 * Tudo é aberto direto da fonte oficial, sem login e sem API própria.
 */
val CATALOG_ITEMS: List<CatalogItem> = listOf(
    // ---------------- Filmes ----------------
    CatalogItem(
        id = "film_bbb",
        title = "Big Buck Bunny",
        subtitle = "Animação · 2008 · 10 min",
        description = "Curta aberto da Blender Foundation (CC BY).",
        category = MediaCategory.MOVIES,
        mode = CatalogMode.STREAM,
        url = "$IA/BigBuckBunny_124/Content/big_buck_bunny_720p_surround.mp4",
        coverUrl = archiveCover("BigBuckBunny_124")
    ),
    CatalogItem(
        id = "film_sintel",
        title = "Sintel",
        subtitle = "Fantasia · 2010 · 15 min",
        description = "Curta da Blender Foundation (CC BY), dublagem original em inglês.",
        category = MediaCategory.MOVIES,
        mode = CatalogMode.STREAM,
        url = "$IA/Sintel/sintel-2048-stereo.mp4",
        coverUrl = archiveCover("Sintel")
    ),
    CatalogItem(
        id = "film_ed",
        title = "Elephants Dream",
        subtitle = "Animação · 2006 · 11 min",
        description = "Primeiro curta aberto da Blender Foundation (CC BY).",
        category = MediaCategory.MOVIES,
        mode = CatalogMode.STREAM,
        url = "$IA/ElephantsDream/ed_hd.mp4",
        coverUrl = archiveCover("ElephantsDream")
    ),
    CatalogItem(
        id = "film_tos",
        title = "Tears of Steel",
        subtitle = "Ficção · 2012 · 12 min",
        description = "Curta de ficção com efeitos especiais (CC BY).",
        category = MediaCategory.MOVIES,
        mode = CatalogMode.STREAM,
        url = "$IA/satplus-tears-of-steel/tears_of_steel_1080p.mp4",
        coverUrl = archiveCover("satplus-tears-of-steel")
    ),
    CatalogItem(
        id = "film_general",
        title = "The General (1926)",
        subtitle = "Comédia clássica · Buster Keaton",
        description = "Obra-prima do cinema mudo em domínio público.",
        category = MediaCategory.MOVIES,
        mode = CatalogMode.STREAM,
        url = "$IA/TheGeneral/The_General_512kb.mp4",
        coverUrl = archiveCover("TheGeneral")
    ),
    CatalogItem(
        id = "film_hisgirl",
        title = "His Girl Friday (1940)",
        subtitle = "Comédia romântica · 92 min",
        description = "Clássico de Howard Hawks em domínio público.",
        category = MediaCategory.MOVIES,
        mode = CatalogMode.STREAM,
        url = "$IA/HisGirlFriday/MoviePowderPresentsHisGirlFriday_512kb.mp4",
        coverUrl = archiveCover("HisGirlFriday")
    ),

    // ---------------- Séries ----------------
    CatalogItem(
        id = "ser_hill_101",
        title = "The Beverly Hillbillies",
        subtitle = "T1 E1 · The Clampetts Strike Oil",
        description = "Episódios clássicos em domínio público.",
        category = MediaCategory.SERIES,
        mode = CatalogMode.STREAM,
        url = "$IA/TheBeverlyHillbillies/The%20Beverly%20Hillbillies/Season%201/The%20Beverly%20Hillbillies%20-%20S01E01%20-%20The%20Clampetts%20Strike%20Oil.mp4",
        coverUrl = archiveCover("TheBeverlyHillbillies")
    ),
    CatalogItem(
        id = "ser_hill_102",
        title = "The Beverly Hillbillies",
        subtitle = "T1 E2 · Getting Settled",
        description = "Episódios clássicos em domínio público.",
        category = MediaCategory.SERIES,
        mode = CatalogMode.STREAM,
        url = "$IA/TheBeverlyHillbillies/The%20Beverly%20Hillbillies/Season%201/The%20Beverly%20Hillbillies%20-%20S01E02%20-%20Getting%20Settled.mp4",
        coverUrl = archiveCover("TheBeverlyHillbillies")
    ),
    CatalogItem(
        id = "ser_hill_103",
        title = "The Beverly Hillbillies",
        subtitle = "T1 E3 · Meanwhile, Back at the Cabin",
        description = "Episódios clássicos em domínio público.",
        category = MediaCategory.SERIES,
        mode = CatalogMode.STREAM,
        url = "$IA/TheBeverlyHillbillies/The%20Beverly%20Hillbillies/Season%201/The%20Beverly%20Hillbillies%20-%20S01E03%20-%20Meanwhile%2C%20Back%20at%20the%20Cabin.mp4",
        coverUrl = archiveCover("TheBeverlyHillbillies")
    ),
    CatalogItem(
        id = "ser_dickvan",
        title = "The Dick Van Dyke Show",
        subtitle = "Ep. Hustling the Hustler (1962)",
        description = "Episódio clássico em domínio público.",
        category = MediaCategory.SERIES,
        mode = CatalogMode.STREAM,
        url = "$IA/TheDickVanDykeShow/The-Dick_Van_Dyke-Show-10-24-62_512kb.mp4",
        coverUrl = archiveCover("TheDickVanDykeShow")
    ),

    // ---------------- Anime ----------------
    CatalogItem(
        id = "anime_gigantor",
        title = "Gigantor (1964)",
        subtitle = "Anime clássico · episódio",
        description = "Robô gigante da era de ouro da animação japonesa.",
        category = MediaCategory.ANIME,
        mode = CatalogMode.STREAM,
        url = "$IA/Gigantor/Gigantor.mp4",
        coverUrl = archiveCover("Gigantor")
    ),
    CatalogItem(
        id = "anime_pp_101",
        title = "Prince Planet",
        subtitle = "T1 E1 · A Boy from Outer Space",
        description = "Anime dos anos 1960 (dublagem em inglês).",
        category = MediaCategory.ANIME,
        mode = CatalogMode.STREAM,
        url = "$IA/prince-planet-1965-1966-yusei-shounen-papi-eng-dub/Prince%20Planet/01%20-%20A%20Boy%20from%20Outer%20Space.mp4",
        coverUrl = archiveCover("prince-planet-1965-1966-yusei-shounen-papi-eng-dub")
    ),
    CatalogItem(
        id = "anime_pp_102",
        title = "Prince Planet",
        subtitle = "T1 E2 · Giant on the Matters",
        description = "Anime dos anos 1960 (dublagem em inglês).",
        category = MediaCategory.ANIME,
        mode = CatalogMode.STREAM,
        url = "$IA/prince-planet-1965-1966-yusei-shounen-papi-eng-dub/Prince%20Planet/02%20-%20Giant%20on%20the%20Matters.mp4",
        coverUrl = archiveCover("prince-planet-1965-1966-yusei-shounen-papi-eng-dub")
    ),
    CatalogItem(
        id = "anime_pp_103",
        title = "Prince Planet",
        subtitle = "T1 E3 · The Formidable Rival",
        description = "Anime dos anos 1960 (dublagem em inglês).",
        category = MediaCategory.ANIME,
        mode = CatalogMode.STREAM,
        url = "$IA/prince-planet-1965-1966-yusei-shounen-papi-eng-dub/Prince%20Planet/03%20-%20The%20Formidable%20Rival.mp4",
        coverUrl = archiveCover("prince-planet-1965-1966-yusei-shounen-papi-eng-dub")
    ),
    CatalogItem(
        id = "anime_muse",
        title = "Muse Asia",
        subtitle = "Anime oficial grátis · YouTube",
        description = "Episódios oficiais de anime no canal Muse Asia.",
        category = MediaCategory.ANIME,
        mode = CatalogMode.WEB,
        url = "https://www.youtube.com/@MuseAsia"
    ),
    CatalogItem(
        id = "anime_anione",
        title = "Ani-One Asia",
        subtitle = "Anime oficial grátis · YouTube",
        description = "Episódios oficiais de anime no canal Ani-One Asia.",
        category = MediaCategory.ANIME,
        mode = CatalogMode.WEB,
        url = "https://www.youtube.com/@AniOneAsia"
    ),
    CatalogItem(
        id = "anime_crunchy",
        title = "Crunchyroll",
        subtitle = "Anime oficial · catálogo grátis e assinatura",
        description = "Anime oficial em português; abre no WebView do app.",
        category = MediaCategory.ANIME,
        mode = CatalogMode.WEB,
        url = "https://www.crunchyroll.com/pt-br"
    ),
    CatalogItem(
        id = "anime_pluto",
        title = "Pluto TV",
        subtitle = "Canais grátis ao vivo · filmes, séries e anime",
        description = "Canais lineares gratuitos da Pluto TV no WebView.",
        category = MediaCategory.ANIME,
        mode = CatalogMode.WEB,
        url = "https://pluto.tv/br/"
    ),

    // ---------------- Mangá / Manhwa ----------------
    CatalogItem(
        id = "manga_plus",
        title = "MANGA Plus",
        subtitle = "Mangá oficial · Shueisha",
        description = "Mangá oficial em português, incluindo capítulos grátis simultâneos.",
        category = MediaCategory.MANGA,
        mode = CatalogMode.WEB,
        url = "https://mangaplus.shueisha.co.jp/"
    ),
    CatalogItem(
        id = "manga_webtoon",
        title = "WEBTOON",
        subtitle = "Manhwa oficial · em português",
        description = "Manhwas e webcomics oficiais em português.",
        category = MediaCategory.MANGA,
        mode = CatalogMode.WEB,
        url = "https://www.webtoons.com/pt-br/"
    ),
    CatalogItem(
        id = "manga_tapas",
        title = "Tapas",
        subtitle = "Webcomics e novels oficiais",
        description = "Catálogo oficial de webcomics e novels.",
        category = MediaCategory.MANGA,
        mode = CatalogMode.WEB,
        url = "https://tapas.io/"
    )
)
