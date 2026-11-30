package com.semlimites.player;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerVitalsTest {
    private static final float DT = 1f / 60f;

    private static void run(PlayerVitals v, float seconds) {
        for (int i = 0; i < Math.round(seconds / DT); i++) v.update(DT);
    }

    @Test
    void kitCuraEmQuatroSegundosESeConsome() {
        PlayerVitals v = new PlayerVitals();
        Inventory inv = new Inventory();
        inv.addMedkits(1);
        v.damage(50f);
        assertTrue(v.startHeal(inv, false));
        assertEquals(0, inv.medkits(), "o kit é consumido ao começar");
        run(v, 2f);
        assertEquals(75f, v.hp(), 0.6f, "metade do tempo, metade da cura");
        run(v, 2.5f);
        assertEquals(100f, v.hp(), 1e-3f, "cura completa não passa do máximo");
        assertFalse(v.isHealing());
    }

    @Test
    void naoCuraComVidaCheia() {
        PlayerVitals v = new PlayerVitals();
        Inventory inv = new Inventory();
        inv.addMedkits(2);
        assertFalse(v.canHeal(inv, false));
        assertFalse(v.startHeal(inv, false));
        assertEquals(2, inv.medkits(), "sem efeito: o kit não é gasto");
    }

    @Test
    void naoCuraSemKit() {
        PlayerVitals v = new PlayerVitals();
        v.damage(30f);
        assertFalse(v.startHeal(new Inventory(), false));
    }

    @Test
    void naoCuraDuranteARecarga() {
        PlayerVitals v = new PlayerVitals();
        Inventory inv = new Inventory();
        inv.addMedkits(1);
        v.damage(30f);
        assertFalse(v.startHeal(inv, true), "recarga em andamento impede o kit");
        assertEquals(1, inv.medkits());
    }

    @Test
    void naoIniciaDuasCurasAoMesmoTempo() {
        PlayerVitals v = new PlayerVitals();
        Inventory inv = new Inventory();
        inv.addMedkits(2);
        v.damage(60f);
        assertTrue(v.startHeal(inv, false));
        assertFalse(v.startHeal(inv, false));
        assertEquals(1, inv.medkits());
    }

    @Test
    void danoInterrompeACuraSemDevolverOKit() {
        PlayerVitals v = new PlayerVitals();
        Inventory inv = new Inventory();
        inv.addMedkits(1);
        v.damage(50f);
        v.startHeal(inv, false);
        run(v, 1f);
        v.damage(10f);
        assertFalse(v.isHealing(), "dano interrompe");
        float hpAposDano = v.hp();
        run(v, 3f);
        assertEquals(hpAposDano, v.hp(), 1e-3f, "não continua curando sozinho");
        assertEquals(0, inv.medkits(), "o kit não volta");
    }

    @Test
    void mortoNaoCura() {
        PlayerVitals v = new PlayerVitals();
        Inventory inv = new Inventory();
        inv.addMedkits(1);
        v.damage(500f);
        assertTrue(v.isDead());
        assertFalse(v.startHeal(inv, false));
    }
}
