package com.semlimites.anim;

import com.semlimites.camera.BodyFacing;
import org.junit.jupiter.api.Test;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroundMovementTest {
    private static final float DT = 1f / 60f;

    /** Roda {@code n} quadros com o analógico fixo e devolve o movimento ao longo do caminho. */
    private static void run(GroundMovement g, int n, float jx, float jy, float cam, boolean runHeld, boolean canRun) {
        for (int i = 0; i < n; i++) g.update(DT, jx, jy, cam, runHeld, canRun, 1f, false);
    }

    @Test
    void paraFrenteAnda() {
        GroundMovement g = new GroundMovement(0f);
        run(g, 1, 0f, 1f, 0f, false, true);
        assertEquals(GroundMovement.Kind.WALK, g.kind());
        assertEquals(GroundMovement.WALK_MS, g.speedMs(), 1e-4f);
        assertEquals(0f, g.bodyYawDeg(), 1e-4f, "já estava alinhado: não gira");
    }

    /** Ângulo esperado pelo menor caminho (o yaw é cíclico: 270° e -90° são o mesmo). */
    private static void assertYaw(float esperado, float obtido, float tol, String msg) {
        float diff = Math.abs(BodyFacing.shortestDeltaDeg(obtido, esperado));
        assertTrue(diff <= tol, msg + " (esperado " + esperado + ", obtido " + obtido + ")");
    }

    @Test
    void esquerdaGiraParaAEsquerdaEDepoisAnda() {
        GroundMovement g = new GroundMovement(0f);
        g.setTurnDps(90f);                      // giro lento: o primeiro quadro ainda está quase a 90° do alvo
        run(g, 1, -1f, 0f, 0f, false, true);
        assertTrue(g.speedMs() < 0.05f * GroundMovement.WALK_MS, "quase a 90° de erro: praticamente não anda");
        // com erro de 180° (trás), o corpo gira no lugar sem clipe
        GroundMovement tras = new GroundMovement(0f);
        run(tras, 1, 0f, -1f, 0f, false, true);
        assertEquals(GroundMovement.Kind.TURNING, tras.kind(), "com erro acima de 90° gira no lugar, sem clipe");
        assertEquals(0f, tras.speedMs(), 1e-6f);
        run(g, 90, -1f, 0f, 0f, false, true);
        assertYaw(90f, g.bodyYawDeg(), 1.5f, "gira para a esquerda da câmera (yaw +90 = esquerda de yaw 0)");
        assertEquals(GroundMovement.Kind.WALK, g.kind());
        assertTrue(g.speedMs() > 0f, "depois de alinhado, anda para frente (no sentido do corpo)");
    }

    @Test
    void direitaGiraParaADireitaEDepoisAnda() {
        GroundMovement g = new GroundMovement(0f);
        run(g, 60, 1f, 0f, 0f, false, true);
        assertYaw(-90f, g.bodyYawDeg(), 1.5f, "gira para a direita da câmera (yaw -90 = direita de yaw 0)");
        assertEquals(GroundMovement.Kind.WALK, g.kind());
        // o sentido do movimento é a frente do corpo: a frente de yaw -90 é o vetor (-1, 0, 0), a direita de yaw 0
        com.badlogic.gdx.math.Vector3 f = new BodyFacingProbe(g.bodyYawDeg()).forward();
        assertEquals(-1f, f.x, 0.02f, "a frente do corpo aponta para a direita da câmera");
    }

    @Test
    void trasGiraDeMeiaVoltaEAndaParaFrenteNaquelaDirecao() {
        GroundMovement g = new GroundMovement(0f);
        run(g, 1, 0f, -1f, 0f, false, true);
        assertEquals(GroundMovement.Kind.TURNING, g.kind(), "o trás não anda de costas: gira primeiro");
        run(g, 120, 0f, -1f, 0f, false, true);
        assertEquals(180f, Math.abs(g.bodyYawDeg()), 1.5f, "virou para trás");
        assertEquals(GroundMovement.Kind.WALK, g.kind());
        assertTrue(g.speedMs() > 0f, "anda para frente, na direção em que o corpo está virado");
    }

    @Test
    void giroRespeitaAVelocidadeAngularAjustavel() {
        GroundMovement g = new GroundMovement(0f);
        g.setTurnDps(180f);
        run(g, 60, 0f, -1f, 0f, false, true);           // 1 s
        float virou = Math.abs(BodyFacing.shortestDeltaDeg(0f, g.bodyYawDeg()));
        assertTrue(virou <= 180f + 0.5f, "não passa de 180°/s: " + virou);
        assertTrue(virou >= 170f, "chega perto disso em 1 s: " + virou);
    }

    @Test
    void diagonalNaoAcelera() {
        GroundMovement reto = new GroundMovement(0f);
        run(reto, 90, 0f, 1f, 0f, false, true);
        GroundMovement diag = new GroundMovement(45f);     // já alinhado com a diagonal (câmera em 0°)
        run(diag, 90, 1f, 1f, 0f, false, true);
        assertTrue(diag.speedMs() <= reto.speedMs() + 1e-4f, "a diagonal não é mais rápida");
    }

    @Test
    void correrComecaNoCliqueSemAnalogico() {
        GroundMovement semBotao = new GroundMovement(0f);
        run(semBotao, 30, 0f, 0f, 0f, false, true);
        assertFalse(semBotao.running(), "sem CORRER, parado, não corre");
        assertEquals(0f, semBotao.speedMs(), 1e-6f);

        // CORRER sem analógico: corre na direção da câmera, já no primeiro quadro (corpo alinhado)
        GroundMovement naCamera = new GroundMovement(0f);
        run(naCamera, 1, 0f, 0f, 0f, true, true);
        assertTrue(naCamera.running(), "o clique já inicia a corrida");
        assertEquals(GroundMovement.RUN_MS, naCamera.speedMs(), 1e-4f);

        GroundMovement corre = new GroundMovement(0f);
        run(corre, 1, 0f, 1f, 0f, true, true);
        assertTrue(corre.running());
        assertEquals(GroundMovement.RUN_MS, corre.speedMs(), 1e-4f, "velocidade real da corrida");
    }

    @Test
    void analogicoParcialComCorrerAindaCorre() {
        GroundMovement g = new GroundMovement(0f);
        run(g, 1, 0f, 0.5f, 0f, true, true);
        assertTrue(g.running(), "não depende de o analógico estar no máximo");
        assertEquals(GroundMovement.RUN_MS * 0.5f, g.speedMs(), 1e-3f);
    }

    @Test
    void correrBloqueadoPelaPostura() {
        GroundMovement g = new GroundMovement(0f);
        run(g, 1, 0f, 1f, 0f, true, false);
        assertFalse(g.running());
        assertEquals(GroundMovement.Kind.WALK, g.kind());
    }

    @Test
    void mirarAndaMaisDevagar() {
        GroundMovement g = new GroundMovement(0f);
        g.update(DT, 0f, 1f, 0f, false, true, 1f, true);
        assertEquals(GroundMovement.WALK_MS * GroundMovement.AIM_WALK_FACTOR, g.speedMs(), 1e-4f);
    }

    @Test
    void mirandoOCorpoFicaVoltadoParaACameraENaoAndaDeLado() {
        GroundMovement g = new GroundMovement(90f);           // corpo virado para a direita da câmera
        for (int i = 0; i < 120; i++) g.update(DT, 1f, 0f, 0f, false, true, 1f, true);   // analógico para a direita
        assertYaw(0f, g.bodyYawDeg(), 1.5f, "ao mirar, o corpo volta a olhar para a câmera");
        assertEquals(0f, g.speedMs(), 1e-6f, "lateral não anda mirando (sem strafe)");
        for (int i = 0; i < 120; i++) g.update(DT, 0f, -1f, 0f, false, true, 1f, true);  // trás
        assertEquals(0f, g.speedMs(), 1e-6f, "trás não anda mirando (sem marcha à ré)");
        assertYaw(0f, g.bodyYawDeg(), 1.5f, "e não gira para o analógico");
        g.update(DT, 0f, 1f, 0f, false, true, 1f, true);
        assertTrue(g.speedMs() > 0f, "para frente anda, mais devagar");
    }

    @Test
    void naoHaSaidaLateralNemDeRe() {
        // a interface só tem velocidade para a frente: nenhum vetor lateral ou de costas é produzido
        GroundMovement g = new GroundMovement(0f);
        for (int i = 0; i < 200; i++) {
            float ang = i * 0.1f;
            g.update(DT, (float) Math.sin(ang), (float) Math.cos(ang), 33f, true, true, 1f, false);
            assertTrue(g.speedMs() >= 0f);
            assertTrue(g.kind() != null);
        }
    }

    @Test
    void menorCaminhoNoCruzamentoDoZero() {
        GroundMovement g = new GroundMovement(350f);
        run(g, 60, 0f, 1f, 10f, false, true);     // direção desejada 10°, corpo em 350°
        assertYaw(10f, g.bodyYawDeg(), 1.5f, "vira +20° pelo menor caminho, sem dar a volta");
    }

    /** Vetor de frente de um yaw (mesma convenção de BodyFacing). */
    private static final class BodyFacingProbe {
        private final float yaw;
        BodyFacingProbe(float yaw) { this.yaw = yaw; }
        com.badlogic.gdx.math.Vector3 forward() {
            return new BodyFacing(yaw).forwardFlat(new com.badlogic.gdx.math.Vector3());
        }
    }
}
