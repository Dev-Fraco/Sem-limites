package com.semlimites.world;

import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CircleMoverTest {
    private static final float R = 0.35f;

    /** Parede de x -5..5 e z 1,5..2,5. */
    private static Colliders wall() {
        Colliders c = new Colliders();
        c.addBox(0f, 1f, 2f, 10f, 2f, 1f);
        return c;
    }

    @Test
    void paredeParaOJogadorNaFaceComARaioDeDistancia() {
        CircleMover m = new CircleMover(R);
        Vector3 p = new Vector3(0f, 0f, 0f);
        Colliders c = wall();
        for (int i = 0; i < 60; i++) m.move(p, 0f, 0.1f, c);   // 6 m de tentativa, passos de 0,1 m
        assertEquals(1.5f - R, p.z, 1e-4f);
    }

    @Test
    void deslizaAoLongoDaParede() {
        CircleMover m = new CircleMover(R);
        Vector3 p = new Vector3(-2f, 0f, 0f);
        Colliders c = wall();
        for (int i = 0; i < 40; i++) m.move(p, 0.1f, 0.1f, c);  // diagonal contra a parede
        assertEquals(1.5f - R, p.z, 1e-4f, "para na face");
        assertEquals(2f, p.x, 1e-3f, "continua andando de lado");
    }

    @Test
    void semObstaculoAndaLivre() {
        CircleMover m = new CircleMover(R);
        Vector3 p = new Vector3();
        m.move(p, 1f, -2f, new Colliders());
        assertEquals(1f, p.x, 1e-6f);
        assertEquals(-2f, p.z, 1e-6f);
    }

    @Test
    void passoGrandeNaoAtravessaAParede() {
        CircleMover m = new CircleMover(R);
        Vector3 p = new Vector3(0f, 0f, 0f);
        m.move(p, 0f, 5f, wall());   // um passo de 5 m, bem maior que a parede
        assertEquals(1.5f - R, p.z, 1e-4f);
    }
}
