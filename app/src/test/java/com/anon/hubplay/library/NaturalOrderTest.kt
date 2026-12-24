package com.anon.hubplay.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NaturalOrderTest {

    @Test
    fun ordena_numeros_simples() {
        val sorted = NaturalOrder.sort(listOf("10", "2", "1", "20", "3"))
        assertEquals(listOf("1", "2", "3", "10", "20"), sorted)
    }

    @Test
    fun ordena_paginas_com_prefixo() {
        val sorted = NaturalOrder.sort(listOf("pagina10.png", "pagina2.png", "pagina1.png"))
        assertEquals(listOf("pagina1.png", "pagina2.png", "pagina10.png"), sorted)
    }

    @Test
    fun digitos_com_zeros_a_esquerda() {
        val sorted = NaturalOrder.sort(listOf("cap_010.jpg", "cap_002.jpg", "cap_001.jpg", "cap_100.jpg"))
        assertEquals(listOf("cap_001.jpg", "cap_002.jpg", "cap_010.jpg", "cap_100.jpg"), sorted)
    }

    @Test
    fun ordena_caminhos_com_pastas_de_capitulos() {
        val input = listOf(
            "cap2/pagina10.png",
            "cap1/pagina10.png",
            "cap1/pagina2.png",
            "cap2/pagina1.png",
            "cap1/pagina1.png"
        )
        val sorted = NaturalOrder.sort(input)
        assertEquals(
            listOf(
                "cap1/pagina1.png",
                "cap1/pagina2.png",
                "cap1/pagina10.png",
                "cap2/pagina1.png",
                "cap2/pagina10.png"
            ),
            sorted
        )
    }

    @Test
    fun comparacao_ignora_caixa() {
        assertTrue(NaturalOrder.compare("Pagina2.png", "pagina10.png") < 0)
        assertTrue(NaturalOrder.compare("A10", "a2") > 0)
        assertEquals(0, NaturalOrder.compare("PAGINA02", "pagina2"))
    }

    @Test
    fun natureza_compara_trechos_mistos() {
        val sorted = NaturalOrder.sort(listOf("v1.10.2", "v1.2.10", "v1.2.2"))
        assertEquals(listOf("v1.2.2", "v1.2.10", "v1.10.2"), sorted)
    }
}
