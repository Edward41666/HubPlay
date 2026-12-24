package com.anon.hubplay.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    @Test
    fun catalogo_tem_todas_as_categorias() {
        MediaCategory.entries.forEach { category ->
            val count = CATALOG_ITEMS.count { it.category == category }
            assertTrue("Categoria ${category.label} sem itens no catalogo", count > 0)
        }
    }

    @Test
    fun catalogo_tem_itens_postos_e_urls_https() {
        val stream = CATALOG_ITEMS.filter { it.mode == CatalogMode.STREAM }
        val web = CATALOG_ITEMS.filter { it.mode == CatalogMode.WEB }
        assertFalse("Catalogo sem videos em streaming", stream.isEmpty())
        assertFalse("Catalogo sem atalhos web", web.isEmpty())
        CATALOG_ITEMS.forEach { item ->
            assertTrue("URL invalida em ${item.id}", item.url.startsWith("https://"))
            assertTrue("ID duplicado: ${item.id}", CATALOG_ITEMS.count { it.id == item.id } == 1)
        }
    }
}
