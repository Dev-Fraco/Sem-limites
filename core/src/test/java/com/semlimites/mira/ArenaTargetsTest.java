package com.semlimites.mira;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArenaTargetsTest {
    @Test
    void oitoTirosDeVinteECincoAbatemUmAlvoDeDuzentos() {
        ArenaTargets a = new ArenaTargets(3);
        for (int i = 0; i < 7; i++) assertFalse(a.registerHit(0, 25f));
        assertTrue(a.registerHit(0, 25f), "o oitavo tiro abate (200 de vida)");
        assertFalse(a.alive(0));
        assertEquals(1, a.kills, "um abate");
        assertEquals(8, a.hits);
        assertEquals(200f, a.damageTotal, 1e-4f);
    }

    @Test
    void alvoMortoNaoRecebeMaisAcertos() {
        ArenaTargets a = new ArenaTargets(1);
        for (int i = 0; i < 8; i++) a.registerHit(0, 25f);
        assertFalse(a.registerHit(0, 25f), "não conta de novo");
        assertEquals(8, a.hits);
        assertEquals(1, a.kills);
    }

    @Test
    void voltaDepoisDeRespawnSegundos() {
        ArenaTargets a = new ArenaTargets(1);
        for (int i = 0; i < 8; i++) a.registerHit(0, 25f);
        assertFalse(a.tick(0, 2.0f));
        assertFalse(a.alive(0));
        assertTrue(a.tick(0, 0.6f), "passou de 2,5 s: volta");
        assertTrue(a.alive(0));
        assertEquals(ArenaTargets.HP, a.hp(0), 1e-6f, "volta com vida cheia");
        assertFalse(a.tick(0, 1f), "vivo: nada a fazer");
    }

    @Test
    void esperaOsSegundosDeRespawn() {
        ArenaTargets a = new ArenaTargets(1);
        for (int i = 0; i < 8; i++) a.registerHit(0, 25f);
        assertEquals(BotMira.RESPAWN_SEG, a.respawnLeft(0), 1e-6f);
    }

    @Test
    void tirosEZerarOsNumeros() {
        ArenaTargets a = new ArenaTargets(2);
        a.registerShot();
        a.registerShot();
        a.registerHit(1, 10f);
        a.resetStats();
        assertEquals(0, a.shots);
        assertEquals(0, a.hits);
        assertEquals(0f, a.damageTotal, 0f);
    }
}
