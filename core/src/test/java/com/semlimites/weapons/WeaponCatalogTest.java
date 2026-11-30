package com.semlimites.weapons;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WeaponCatalogTest {
    @Test
    void saoNoveArmasNaOrdemDaAbertura() {
        assertEquals(9, WeaponCatalog.COUNT);
        assertEquals("AKM", WeaponCatalog.NAMES[0]);
        assertEquals("MAGNUM 357", WeaponCatalog.NAMES[8]);
        assertEquals(6, WeaponCatalog.indexOf("AWM"));
        assertEquals(-1, WeaponCatalog.indexOf("INEXISTENTE"));
    }

    @Test
    void categoriasDasArmas() {
        assertEquals(WeaponCatalog.Category.FUZIL, WeaponCatalog.category(0));
        assertEquals(WeaponCatalog.Category.PRECISAO, WeaponCatalog.category(6));
        assertEquals(WeaponCatalog.Category.ESPINGARDA, WeaponCatalog.category(7));
        assertEquals(WeaponCatalog.Category.REVOLVER, WeaponCatalog.category(8));
        assertEquals(WeaponCatalog.Category.FUZIL, WeaponCatalog.category(99), "fora da faixa: fuzil");
    }
}
