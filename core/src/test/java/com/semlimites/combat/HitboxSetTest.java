package com.semlimites.combat;

import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class HitboxSetTest {
    private static final Vector3 BOT = new Vector3(0f, 0f, 20f);
    private final HitboxSet hb = HitboxSet.trainingProxy();

    private HitboxSet.Hit shoot(Vector3 origin, Vector3 toward) {
        Ray r = new Ray(origin, new Vector3(toward).sub(origin).nor());
        return hb.raycast(r, BOT, 100f);
    }

    @Test
    void miraNoCentroDoPeitoAtingeTronco_naoCabeca() {
        // a 1,50 m: a mira central antiga caía aqui e era contada como cabeça
        HitboxSet.Hit h = shoot(new Vector3(0f, 1.5f, 0f), new Vector3(0f, 1.5f, 20f));
        assertNotNull(h);
        assertEquals(BodyRegion.TORSO, h.region);
    }

    @Test
    void cabecaSoAcimaDoLimiteDoPescoco() {
        HitboxSet.Hit h = shoot(new Vector3(0f, 1.65f, 0f), new Vector3(0f, 1.65f, 20f));
        assertEquals(BodyRegion.HEAD, h.region);
        HitboxSet.Hit baixo = shoot(new Vector3(0f, 1.51f, 0f), new Vector3(0f, 1.51f, 20f));
        assertEquals(BodyRegion.TORSO, baixo.region);
    }

    @Test
    void tiroDeCimaQueAtingeAbacaDaCabecaContaComoCabeca() {
        HitboxSet.Hit h = shoot(new Vector3(0f, 2.5f, 0f), new Vector3(0f, 1.65f, 20f));
        assertEquals(BodyRegion.HEAD, h.region);
    }

    @Test
    void bracoEPernaSaoRegioesProprias() {
        assertEquals(BodyRegion.ARMS, shoot(new Vector3(0.3f, 1.2f, 0f), new Vector3(0.3f, 1.2f, 20f)).region);
        assertEquals(BodyRegion.LEGS, shoot(new Vector3(0.12f, 0.5f, 0f), new Vector3(0.12f, 0.5f, 20f)).region);
    }

    @Test
    void foraDoCorpoNaoAcerta() {
        assertNull(shoot(new Vector3(2f, 1.2f, 0f), new Vector3(2f, 1.2f, 20f)));
    }

    @Test
    void distanciaMaximaRespeitada() {
        Ray r = new Ray(new Vector3(0f, 1.5f, 0f), new Vector3(0f, 0f, 1f));
        assertNull(hb.raycast(r, BOT, 10f), "o alvo está a 20 m");
    }
}
