package com.anon.hubplay.library

import java.text.Normalizer

/**
 * Extrai temporada/episódio de nomes de arquivo comuns em bibliotecas locais.
 * Suporta: S01E02, s1e2, 1x02, "Temporada 2 Ep 05", "T02 Ep 03", "Ep 02", "Ep. 12", "E03".
 */
object EpisodeParser {

    data class EpisodeInfo(val season: Int, val episode: Int)

    private const val NOT_ALNUM_BEFORE = "(?<![a-z0-9])"
    private const val NOT_ALNUM_AFTER = "(?![a-z0-9])"

    private val sxe = Regex("""(?i)${NOT_ALNUM_BEFORE}S(\d{1,2})\s*[._\- ]?\s*E(\d{1,4})${NOT_ALNUM_AFTER}""")
    private val nx = Regex("""(?i)${NOT_ALNUM_BEFORE}(\d{1,2})x(\d{1,4})${NOT_ALNUM_AFTER}""")
    private val seasonEp = Regex("""(?i)${NOT_ALNUM_BEFORE}temporada\s*(\d{1,2})${NOT_ALNUM_AFTER}.*?${NOT_ALNUM_BEFORE}(?:epis[oó]dio|ep)\.?[\s._\-]*(\d{1,4})${NOT_ALNUM_AFTER}""")
    private val tEp = Regex("""(?i)${NOT_ALNUM_BEFORE}T(\d{1,2})\s*[._\- ]\s*(?:epis[oó]dio|ep)\.?[\s._\-]*(\d{1,4})${NOT_ALNUM_AFTER}""")
    private val epWord = Regex("""(?i)${NOT_ALNUM_BEFORE}(?:epis[oó]dio|ep)\.?[\s._\-]*(\d{1,4})${NOT_ALNUM_AFTER}""")
    private val eOnly = Regex("""(?i)${NOT_ALNUM_BEFORE}E(\d{1,4})${NOT_ALNUM_AFTER}""")

    private val seasonWord = Regex("""(?i)${NOT_ALNUM_BEFORE}temporada\s*(\d{1,2})${NOT_ALNUM_AFTER}""")
    private val seasonTag = Regex("""(?i)${NOT_ALNUM_BEFORE}S(\d{1,2})${NOT_ALNUM_AFTER}""")

    private val qualityTokens = Regex(
        """(?i)${NOT_ALNUM_BEFORE}(?:2160p|1080p|720p|480p|360p|4k|uhd|fhd|hd|sd|hevc|x265|x264|h\.?264|h\.?265|10bit|8bit|web-?dl|webrip|web|bluray|blu-ray|bdrip|brrip|dvdrip|hdtv|aac|ac3|eac3|dts|flac|dual|dual[ -]?audio|dublado|legendado|pt-br|ptbr|hdr|remux|proper|repack)${NOT_ALNUM_AFTER}"""
    )
    private val bracketTag = Regex("""\[[^\]]*]""")
    private val parenTag = Regex("""\([^)]*\)""")
    private val separators = Regex("""[._]+""")
    private val spaces = Regex("""\s+""")
    private val episodeOnly = Regex("""(?i)^(?:epis[oó]dio|ep|e|cap[ií]tulo|cap)[ ._\-]*\d+$""")

    fun parse(fileName: String): EpisodeInfo? {
        val name = fileName.substringBeforeLast('.').ifBlank { fileName }

        sxe.find(name)?.let { m ->
            return sanitize(m.groupValues[1].toInt(), m.groupValues[2].toInt())
        }
        nx.find(name)?.let { m ->
            return sanitize(m.groupValues[1].toInt(), m.groupValues[2].toInt())
        }
        seasonEp.find(name)?.let { m ->
            return sanitize(m.groupValues[1].toInt(), m.groupValues[2].toInt())
        }
        tEp.find(name)?.let { m ->
            return sanitize(m.groupValues[1].toInt(), m.groupValues[2].toInt())
        }
        epWord.find(name)?.let { m ->
            val ep = m.groupValues[1].toIntOrNull() ?: return null
            val season = explicitSeason(name) ?: 1
            return sanitize(season, ep)
        }
        eOnly.find(name)?.let { m ->
            val ep = m.groupValues[1].toIntOrNull() ?: return null
            val season = explicitSeason(name) ?: 1
            return sanitize(season, ep)
        }
        return null
    }

    /**
     * Nome da série/anime a partir do prefixo do arquivo antes do marcador de episódio.
     * Ex.: "Show.S01E02.1080p.mkv" -> "Show"; "S01E02.mkv" -> null (usar nome da pasta).
     */
    fun showName(fileName: String): String? {
        val name = fileName.substringBeforeLast('.').ifBlank { fileName }
        val match = sxe.find(name) ?: nx.find(name) ?: seasonEp.find(name)
            ?: tEp.find(name) ?: epWord.find(name) ?: eOnly.find(name) ?: return null
        val prefix = name.substring(0, match.range.first)
        val cleaned = cleanTitle(prefix)
        if (cleaned.isBlank() || episodeOnly.matches(cleaned)) return null
        return cleaned
    }

    private fun explicitSeason(name: String): Int? {
        seasonWord.find(name)?.let { return it.groupValues[1].toIntOrNull() }
        seasonTag.find(name)?.let { return it.groupValues[1].toIntOrNull() }
        return null
    }

    private fun sanitize(season: Int, episode: Int): EpisodeInfo? {
        if (episode <= 0) return null
        return EpisodeInfo(season = season.coerceAtLeast(1), episode = episode)
    }

    /** Remove tags de episódio, qualidade, grupos e extensão para exibir um título legível. */
    fun cleanTitle(fileName: String): String {
        val original = fileName.substringBeforeLast('.').ifBlank { fileName }
        var s = original
        s = bracketTag.replace(s, " ")
        s = sxe.replace(s, " ")
        s = nx.replace(s, " ")
        s = seasonEp.replace(s, " ")
        s = tEp.replace(s, " ")
        s = seasonWord.replace(s, " ")
        s = epWord.replace(s, " ")
        s = eOnly.replace(s, " ")
        s = qualityTokens.replace(s, " ")
        s = parenTag.replace(s, " ")
        s = separators.replace(s, " ")
        s = spaces.replace(s, " ").trim()
        s = s.trim('-', '_', '.', ' ', '[', ']', '(', ')')
        return if (s.isBlank()) original else s
    }

    /** Minúsculas, sem acentos — usado para comparar nomes de pastas. */
    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return decomposed.replace(Regex("""\p{M}+"""), "").lowercase().trim()
    }
}
