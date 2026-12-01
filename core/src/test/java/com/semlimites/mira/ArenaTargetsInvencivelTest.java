package com.semlimites.mira;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArenaTargetsInvencivelTest {
    @Test
    void alvoInvencivelNuncaMorre() {
        ArenaTargets a = new ArenaTargets(2, true);
        for (int i = 0; i < 50; i++) {
            assertFalse(a.registerHit(0, 25f), "acerto não abate o alvo invencível");
        }
        assertTrue(a.alive(0), "continua em pé");
        assertEquals(0, a.kills);
        assertEquals(50, a.hits, "os acertos são contados");
        assertEquals(50 * 25f, a.damageTotal, 1e-3f, "o dano é contado");
        assertEquals(ArenaTargets.HP, a.hp(0), 1e-6f, "a vida não cai");
    }

    @Test
    void padraoAindaMorre() {
        ArenaTargets a = new ArenaTargets(1);
        assertTrue(a.registerHit(0, ArenaTargets.HP), "o alvo normal morre com dano suficiente");
        assertFalse(a.alive(0));
    }
}
