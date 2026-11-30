package com.semlimites.hud;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudInputTest {
    private HudLayout layout;
    private HudInput in;

    /** Centro de um controle, em coordenadas com Y para cima. */
    private float cx(ButtonId id) { return layout.spot(id).cx; }
    private float cy(ButtonId id) { return layout.spot(id).cy; }

    @BeforeEach
    void setUp() {
        layout = HudLayout.of(1280, 720);
        in = new HudInput(layout);
    }

    @Test
    void controleDeTocoValeUmaVezPorPressao() {
        in.down(1, cx(ButtonId.JUMP), cy(ButtonId.JUMP));
        assertTrue(in.consumeTap(ButtonId.JUMP));
        assertFalse(in.consumeTap(ButtonId.JUMP), "o dedo parado não repete o pulo");
        in.up(1);
        assertFalse(in.consumeTap(ButtonId.JUMP));
        in.down(1, cx(ButtonId.JUMP), cy(ButtonId.JUMP));
        assertTrue(in.consumeTap(ButtonId.JUMP), "nova pressão, novo acionamento");
    }

    @Test
    void controleDeSegurarFicaAtivoEnquantoODedoEstiver() {
        in.down(1, cx(ButtonId.FIRE), cy(ButtonId.FIRE));
        assertTrue(in.isHeld(ButtonId.FIRE));
        in.dragged(1, cx(ButtonId.FIRE) + 5f, cy(ButtonId.FIRE));
        assertTrue(in.isHeld(ButtonId.FIRE), "arrastar sobre o botão não o solta");
        in.up(1);
        assertFalse(in.isHeld(ButtonId.FIRE));
    }

    @Test
    void segundoDedoNoMesmoBotaoEhIgnorado() {
        in.down(1, cx(ButtonId.FIRE), cy(ButtonId.FIRE));
        in.down(2, cx(ButtonId.FIRE), cy(ButtonId.FIRE));
        in.up(2);
        assertTrue(in.isHeld(ButtonId.FIRE), "soltar o segundo dedo não solta o primeiro");
        in.up(1);
        assertFalse(in.isHeld(ButtonId.FIRE));
    }

    @Test
    void umDedoNaoOcupaDoisControles() {
        in.down(1, cx(ButtonId.FIRE), cy(ButtonId.FIRE));
        in.down(1, cx(ButtonId.RUN), cy(ButtonId.RUN));
        assertFalse(in.isHeld(ButtonId.RUN));
        assertTrue(in.isHeld(ButtonId.FIRE));
    }

    @Test
    void multitoqueCompletoSeparaCadaPapel() {
        // dedo 1: analógico; 2: atirar; 3: correr; 4: mirar; 5: câmera (metade direita, longe dos botões)
        float jx = layout.joyCx, jy = layout.joyCy;
        in.down(1, jx, jy);
        in.dragged(1, jx + 60f, jy);
        in.down(5, 800f, 300f);                     // câmera primeiro: é o único dono do arrasto de câmera
        in.down(2, cx(ButtonId.FIRE), cy(ButtonId.FIRE));
        in.down(3, cx(ButtonId.RUN), cy(ButtonId.RUN));
        in.down(4, cx(ButtonId.AIM), cy(ButtonId.AIM));
        assertTrue(in.isHeld(ButtonId.FIRE) && in.isHeld(ButtonId.RUN) && in.isHeld(ButtonId.AIM));
        assertTrue(in.isLookActive());
        assertTrue(in.joyX() > 0.2f, "analógico para a direita");

        in.dragged(5, 840f, 300f);
        float[] d = in.takeLookDelta(0.18f);
        assertTrue(d[0] < 0f, "arrastar para a direita gira a visão para a direita (yaw diminui)");

        in.up(2);                                   // solta atirar: só ele
        assertFalse(in.isHeld(ButtonId.FIRE));
        assertTrue(in.isHeld(ButtonId.RUN) && in.isHeld(ButtonId.AIM) && in.isLookActive());
        assertTrue(in.joyX() > 0.2f, "analógico continua");

        in.up(1);                                   // solta o analógico
        assertEquals(0f, in.joyX(), 1e-6f);
        assertTrue(in.isLookActive(), "a câmera continua com o dedo 5");
        assertTrue(in.isHeld(ButtonId.RUN));
    }

    @Test
    void toqueEmBotaoNaoInterrompeArrastoDaCamera() {
        in.down(5, 800f, 300f);
        in.down(6, cx(ButtonId.JUMP), cy(ButtonId.JUMP));
        in.consumeTap(ButtonId.JUMP);
        in.up(6);
        in.dragged(5, 820f, 300f);
        assertTrue(in.takeLookDelta(0.18f)[0] != 0f, "a câmera continua girando");
    }

    @Test
    void segundaCameraNaoAssumeOArrasto() {
        in.down(5, 800f, 300f);
        in.down(6, 900f, 400f);
        in.dragged(6, 950f, 400f);
        assertEquals(0f, in.takeLookDelta(0.18f)[0], 1e-6f);
        in.dragged(5, 810f, 300f);
        assertTrue(in.takeLookDelta(0.18f)[0] != 0f);
    }

    @Test
    void toqueNaEsquerdaForaDoAnalogicoNaoFazNada() {
        in.down(1, 200f, 500f);                     // fora da zona do analógico, metade esquerda
        assertFalse(in.isLookActive());
        assertEquals(0f, in.joyX(), 1e-6f);
    }

    @Test
    void analogicoParaCimaETraseiroTemSinaisCorretos() {
        in.down(1, layout.joyCx, layout.joyCy);
        in.dragged(1, layout.joyCx, layout.joyCy + 60f);
        assertTrue(in.joyY() > 0.2f, "para cima é frente");
        in.dragged(1, layout.joyCx, layout.joyCy - 60f);
        assertTrue(in.joyY() < -0.2f, "para baixo é trás");
    }

    @Test
    void botaoVoltarEUmaVez() {
        in.down(1, layout.back.x + 5f, layout.back.y + 5f);
        assertTrue(in.consumeBack());
        assertFalse(in.consumeBack());
    }

    @Test
    void painelAbertoSoltaOsControlesEDesviaOsToques() {
        in.down(1, cx(ButtonId.FIRE), cy(ButtonId.FIRE));
        in.setModal(true);
        assertFalse(in.isHeld(ButtonId.FIRE), "abrir o painel solta o que estava pressionado");
        in.down(2, cx(ButtonId.RUN), cy(ButtonId.RUN));
        assertFalse(in.isHeld(ButtonId.RUN), "no painel, o botão de correr não age");
        float[] t = in.pollModalTap();
        assertNotNull(t);
        assertEquals(cx(ButtonId.RUN), t[0], 1e-3f);
        in.setModal(false);
        in.down(3, cx(ButtonId.RUN), cy(ButtonId.RUN));
        assertTrue(in.isHeld(ButtonId.RUN));
    }

    private static void assertNotNull(Object o) {
        org.junit.jupiter.api.Assertions.assertNotNull(o);
    }

    @Test
    void segurarAtirarEArrastarMoveAMira() {
        // o botão de atirar também é superfície de mira: arrastar com ele segurado gira a mira
        in.down(2, cx(ButtonId.FIRE), cy(ButtonId.FIRE));
        assertTrue(in.isHeld(ButtonId.FIRE));
        in.dragged(2, cx(ButtonId.FIRE), cy(ButtonId.FIRE) + 40f);     // dedo sobe 40 px (Y da tela cresce para cima)
        float[] px = in.takeLookPixels();
        assertTrue(px[1] < 0f, "dedo para cima: pitch negativo, a mira sobe");
        assertEquals(0f, px[0], 1e-5f);
        in.up(2);
        assertFalse(in.isHeld(ButtonId.FIRE));
        assertFalse(in.isLookActive(), "soltar atirar encerra o arrasto");
    }
}
