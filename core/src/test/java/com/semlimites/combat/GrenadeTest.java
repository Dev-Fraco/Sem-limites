package com.semlimites.combat;

import com.badlogic.gdx.math.Vector3;
import com.semlimites.world.Colliders;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GrenadeTest {
    private static final float DT = 1f / 60f;

    @Test
    void arremessoRetoPousaNoChaoEDepoisExplode() {
        Grenade g = Grenade.throwFrom(new Vector3(0f, 1.5f, 0f), new Vector3(0f, 0.5f, 1f), 1f);
        Colliders none = new Colliders();
        boolean exploded = false;
        int frames = 0;
        while (!exploded && frames < 1000) {
            exploded = g.update(DT, none);
            frames++;
        }
        assertTrue(g.isLanded(), "pousou");
        assertEquals(0f, g.position().y, 1e-4f, "no chão");
        assertTrue(g.position().z > 1f, "andou para a frente: " + g.position().z);
        assertEquals(Grenade.FUSE_S, frames * DT, 0.05f, "explode quando o fusível acaba");
    }

    @Test
    void paredeParaAGranada() {
        Colliders c = new Colliders();
        c.addBox(0f, 1f, 3f, 4f, 2f, 0.4f);           // parede em z = 2,8 .. 3,2
        Grenade g = Grenade.throwFrom(new Vector3(0f, 1.5f, 0f), new Vector3(0f, 0f, 1f), 1f);
        for (int i = 0; i < 180; i++) g.update(DT, c);
        assertTrue(g.isLanded());
        assertTrue(g.position().z < 2.8f, "parou antes da parede: " + g.position().z);
    }

    @Test
    void danoCaiComADistancia() {
        assertEquals(Grenade.MAX_DAMAGE, Grenade.damageAt(0f), 1e-4f);
        assertTrue(Grenade.damageAt(3f) < Grenade.damageAt(1f));
        assertEquals(0f, Grenade.damageAt(Grenade.RADIUS_M), 1e-4f);
        assertEquals(0f, Grenade.damageAt(Grenade.RADIUS_M + 1f), 1e-4f);
    }

    @Test
    void paredeProtegeODoDanoDaExplosao() {
        Vector3 centro = new Vector3(0f, 0.3f, 0f);
        Vector3 alvo = new Vector3(3f, 1f, 0f);
        assertTrue(Grenade.damageTo(centro, alvo, new Colliders()) > 0f, "sem parede, há dano");
        Colliders c = new Colliders();
        c.addBox(1.5f, 1f, 0f, 0.4f, 2f, 4f);
        assertEquals(0f, Grenade.damageTo(centro, alvo, c), "a parede bloqueia");
    }

    @Test
    void cargaMaiorArremessaMaisLonge() {
        Colliders none = new Colliders();
        Grenade fraca = Grenade.throwFrom(new Vector3(0f, 1.5f, 0f), new Vector3(0f, 0f, 1f), 0f);
        Grenade forte = Grenade.throwFrom(new Vector3(0f, 1.5f, 0f), new Vector3(0f, 0f, 1f), 1f);
        for (int i = 0; i < 90; i++) { fraca.update(DT, none); forte.update(DT, none); }
        assertTrue(forte.position().z > fraca.position().z);
        assertFalse(fraca.position().equals(forte.position()));
    }
}
