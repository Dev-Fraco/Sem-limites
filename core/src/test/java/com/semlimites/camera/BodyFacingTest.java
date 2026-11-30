package com.semlimites.camera;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BodyFacingTest {
    private static final float DT = 1f / 60f;

    @Test
    void menorCaminhoEntreAngulos() {
        assertEquals(-170f, BodyFacing.shortestDeltaDeg(0f, 190f), 1e-4f);
        assertEquals(170f, BodyFacing.shortestDeltaDeg(0f, -190f), 1e-4f);
        assertEquals(20f, BodyFacing.shortestDeltaDeg(350f, 10f), 1e-4f);
        assertEquals(-20f, BodyFacing.shortestDeltaDeg(10f, 350f), 1e-4f);
    }

    @Test
    void semBotaoDeCorrerOCorpoNaoGiraCom_aCamera() {
        BodyFacing body = new BodyFacing(0f);
        for (int i = 0; i < 600; i++) body.update(DT, 90f + i * 0.5f, false);
        assertEquals(0f, body.yawDeg(), 1e-5f, "parado ou andando sem o botão, o corpo não acompanha a câmera");
    }

    @Test
    void comBotaoDeCorrerSegueACameraSemUltrapassar() {
        BodyFacing body = new BodyFacing(0f);
        float prev = 0f;
        for (int i = 0; i < 240; i++) {
            body.update(DT, 90f, true);
            float now = body.yawDeg();
            assertTrue(now >= prev - 1e-4f, "gira sempre no mesmo sentido: " + prev + " -> " + now);
            assertTrue(now <= 90f + 1e-3f, "não ultrapassa o alvo: " + now);
            prev = now;
        }
        assertEquals(90f, body.yawDeg(), 0.05f, "chega ao yaw da câmera em alguns segundos");
    }

    @Test
    void velocidadeAngularEhLimitada() {
        BodyFacing body = new BodyFacing(0f);
        body.update(0.1f, 180f, true);
        assertTrue(body.yawDeg() <= BodyFacing.TURN_MAX_DPS * 0.1f + 1e-3f, "giro em um quadro: " + body.yawDeg());
        assertTrue(body.yawDeg() > 0f);
    }

    @Test
    void cruzaOZeroPeloCaminhoMaisCurto() {
        BodyFacing body = new BodyFacing(350f);
        for (int i = 0; i < 120; i++) {
            float before = body.yawDeg();
            body.update(DT, 10f, true);
            float step = BodyFacing.shortestDeltaDeg(before, body.yawDeg());
            assertTrue(step >= -1e-4f, "o corpo nunca gira para o lado oposto: passo " + step);
        }
        assertEquals(10f, body.yawDeg(), 0.05f);
    }

    @Test
    void cameraDoOutroLadoNaoInverteOGiro() {
        BodyFacing body = new BodyFacing(0f);
        for (int i = 0; i < 300; i++) {
            float before = body.yawDeg();
            body.update(DT, 170f, true);
            float step = BodyFacing.shortestDeltaDeg(before, body.yawDeg());
            assertTrue(step >= -1e-4f, "passo " + step);
        }
        assertEquals(170f, body.yawDeg(), 0.05f);
    }

    @Test
    void aoSoltarOBotaoOCorpoFicaEstavel() {
        BodyFacing body = new BodyFacing(0f);
        for (int i = 0; i < 30; i++) body.update(DT, 90f, true);
        float held = body.yawDeg();
        for (int i = 0; i < 600; i++) body.update(DT, 200f, false);
        assertEquals(held, body.yawDeg(), 1e-5f, "soltar o botão congela a orientação do corpo");
    }

    @Test
    void direitaDoCorpoSegueAMesmaConvencaoDaCamera() {
        BodyFacing body = new BodyFacing(73f);
        ThirdPersonRig rig = new ThirdPersonRig();
        rig.rotate(73f, 0f);
        com.badlogic.gdx.math.Vector3 a = body.rightFlat(new com.badlogic.gdx.math.Vector3());
        com.badlogic.gdx.math.Vector3 b = rig.rightFlat(new com.badlogic.gdx.math.Vector3());
        assertEquals(0f, a.dst(b), 1e-5f);
    }
}
