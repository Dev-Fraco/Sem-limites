package com.semlimites.camera;

import com.badlogic.gdx.math.Vector3;
import com.semlimites.world.Colliders;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraCollisionTest {
    private static final Vector3 PIVOT = new Vector3(0f, 1.5f, 0f);
    private static final Vector3 FWD = new Vector3(0f, 0f, 1f);   // a câmera fica atrás do pivô, em -Z
    private static final float DESIRED = 3.2f;
    private static final float FRAME = 1f / 60f;

    @Test
    void semParedeAPistaFicaNaDistanciaNormal() {
        CameraCollision cc = new CameraCollision();
        assertEquals(DESIRED, cc.resolve(FRAME, PIVOT, FWD, DESIRED, new Colliders()), 1e-5f);
    }

    @Test
    void paredeAtrasDoJogadorAproximaACamera() {
        Colliders c = new Colliders();
        c.addBox(0f, 1.5f, -1.2f, 4f, 3f, 0.4f);   // face em z = -1,0
        float d = new CameraCollision().resolve(FRAME, PIVOT, FWD, DESIRED, c);
        assertEquals(1.0f - CameraCollision.MARGIN_M, d, 1e-4f);
    }

    @Test
    void paredeMuitoPertoNaoLevaACameraParaDentroDoJogador() {
        Colliders c = new Colliders();
        c.addBox(0f, 1.5f, -0.3f, 4f, 3f, 0.2f);   // face em z = -0,2
        float d = new CameraCollision().resolve(FRAME, PIVOT, FWD, DESIRED, c);
        assertEquals(CameraCollision.MIN_M, d, 1e-5f);
    }

    @Test
    void paredeColadaNaCabecaNuncaFicaDoOutroLado() {
        // parede a 0,35 m atrás do pivô: a câmera não pode passar da parede (z = -0,35 do pivô)
        Colliders c = new Colliders();
        c.addBox(0f, 1.5f, -0.35f - 0.1f, 4f, 3f, 0.2f);
        float d = new CameraCollision().resolve(FRAME, PIVOT, FWD, DESIRED, c);
        assertTrue(d < 0.35f, "a câmera fica entre o pivô e a parede: " + d);
        assertTrue(d >= CameraCollision.MIN_M - 1e-5f);
    }

    @Test
    void paredeAlemDaDistanciaDesejadaNaoMexe() {
        Colliders c = new Colliders();
        c.addBox(0f, 1.5f, -6f, 4f, 3f, 0.4f);
        assertEquals(DESIRED, new CameraCollision().resolve(FRAME, PIVOT, FWD, DESIRED, c), 1e-5f);
    }

    @Test
    void aoSairDaParedeACameraVoltaDevagar() {
        Colliders c = new Colliders();
        c.addBox(0f, 1.5f, -1.2f, 4f, 3f, 0.4f);
        CameraCollision cc = new CameraCollision();
        cc.resolve(FRAME, PIVOT, FWD, DESIRED, c);          // entra na hora
        float first = cc.resolve(FRAME, PIVOT, FWD, DESIRED, new Colliders());
        assertTrue(first < 1.0f, "não pula de volta de uma vez: " + first);
        float later = first;
        for (int i = 0; i < 120; i++) later = cc.resolve(FRAME, PIVOT, FWD, DESIRED, new Colliders());
        assertEquals(DESIRED, later, 0.05f, "depois de 2 s volta à distância normal");
    }
}
