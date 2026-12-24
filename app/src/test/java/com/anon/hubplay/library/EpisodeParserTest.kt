package com.anon.hubplay.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpisodeParserTest {

    @Test
    fun parse_sxe_com_qualidade() {
        assertEquals(EpisodeParser.EpisodeInfo(1, 2), EpisodeParser.parse("Show.S01E02.1080p.WEB-DL.mkv"))
        assertEquals(EpisodeParser.EpisodeInfo(1, 12), EpisodeParser.parse("anime_s01e12.mp4"))
        assertEquals(EpisodeParser.EpisodeInfo(2, 10), EpisodeParser.parse("Série S02 E10 - O Retorno.mkv"))
        assertEquals(EpisodeParser.EpisodeInfo(3, 4), EpisodeParser.parse("Show.S3E4.mkv"))
        assertEquals(EpisodeParser.EpisodeInfo(1, 24), EpisodeParser.parse("Show S01E24"))
    }

    @Test
    fun parse_formato_nx() {
        assertEquals(EpisodeParser.EpisodeInfo(2, 7), EpisodeParser.parse("Show - 2x07 - Dublado.mp4"))
        assertEquals(EpisodeParser.EpisodeInfo(1, 1), EpisodeParser.parse("Serie 1x01 pilot.mkv"))
    }

    @Test
    fun parse_temporada_e_episodio_em_palavras() {
        assertEquals(EpisodeParser.EpisodeInfo(2, 5), EpisodeParser.parse("Temporada 2 Episódio 5.mkv"))
        assertEquals(EpisodeParser.EpisodeInfo(3, 4), EpisodeParser.parse("Temporada 3 - Ep 04.mkv"))
        assertEquals(EpisodeParser.EpisodeInfo(2, 3), EpisodeParser.parse("Show T2 Ep 03.mkv"))
    }

    @Test
    fun parse_ep_avulso_default_temporada_um() {
        assertEquals(EpisodeParser.EpisodeInfo(1, 2), EpisodeParser.parse("Show Ep 02.mkv"))
        assertEquals(EpisodeParser.EpisodeInfo(1, 12), EpisodeParser.parse("Show Ep. 12.mp4"))
        assertEquals(EpisodeParser.EpisodeInfo(1, 8), EpisodeParser.parse("Show episódio 8.mkv"))
    }

    @Test
    fun parse_e_avulso() {
        assertEquals(EpisodeParser.EpisodeInfo(1, 5), EpisodeParser.parse("Show E05.mkv"))
        assertEquals(EpisodeParser.EpisodeInfo(1, 5), EpisodeParser.parse("Show_E05_1080p.mp4"))
    }

    @Test
    fun parse_ep_com_temporada_explicita() {
        assertEquals(EpisodeParser.EpisodeInfo(2, 3), EpisodeParser.parse("Show Temporada 2 Ep 03.mkv"))
        assertEquals(EpisodeParser.EpisodeInfo(4, 9), EpisodeParser.parse("Show S04 Ep 09.mkv"))
    }

    @Test
    fun parse_retorna_nulo_para_filme() {
        assertNull(EpisodeParser.parse("Duna.2021.1080p.WEB-DL.mkv"))
        assertNull(EpisodeParser.parse("Interestelar.mp4"))
        assertNull(EpisodeParser.parse("1920x1080.mkv"))
    }

    @Test
    fun showName_extrai_nome_da_serie() {
        assertEquals("Show", EpisodeParser.showName("Show.S01E02.1080p.WEB-DL.mkv"))
        assertEquals("Show", EpisodeParser.showName("Show_s01e12.mp4"))
        assertEquals("Show", EpisodeParser.showName("[Grupo] Show - 2x07 - Dublado.mp4"))
        assertEquals("Anime Legal", EpisodeParser.showName("[Grupo] Anime Legal - Ep 02 [1080p].mp4"))
        assertNull(EpisodeParser.showName("S01E02 - O Retorno.mkv"))
        assertNull(EpisodeParser.showName("Temporada 2 Episódio 5.mkv"))
        assertNull(EpisodeParser.showName("Duna.2021.1080p.WEB-DL.mkv"))
    }

    @Test
    fun cleanTitle_remove_tags_e_extensao() {
        assertEquals("Show", EpisodeParser.cleanTitle("Show.S01E02.1080p.WEB-DL.mkv"))
        assertEquals("Anime Legal", EpisodeParser.cleanTitle("[Grupo] Anime Legal - Ep 02 [1080p].mp4"))
        assertEquals("Duna 2021", EpisodeParser.cleanTitle("Duna.2021.1080p.WEB-DL.mkv"))
        assertEquals("Interestelar", EpisodeParser.cleanTitle("Interestelar.mp4"))
    }

    @Test
    fun normalize_remove_acentos_e_caixa() {
        assertEquals("manga", EpisodeParser.normalize("Mangá"))
        assertEquals("series", EpisodeParser.normalize("SÉRIES"))
        assertEquals("anime", EpisodeParser.normalize("Anime"))
    }
}
