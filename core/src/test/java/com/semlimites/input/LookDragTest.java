package com.semlimites.input;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LookDragTest {
    private static final float SENS = 0.18f;

    @Test
    void arrastarParaDireitaGiraAVisaoParaADireita() {
        LookDrag d = new LookDrag();
        d.start(1, 100f, 300f);
        assertTrue(d.drag(1, 130f, 300f, SENS));
        assertEquals(-30f * SENS, d.yawDeltaDeg(), 1e-5f, "yaw diminui: a visão vai para a direita");
        assertEquals(0f, d.pitchDeltaDeg(), 1e-5f);
    }

    @Test
    void arrastarParaCimaSobeACamera() {
        LookDrag d = new LookDrag();
        d.start(1, 100f, 300f);
        d.drag(1, 100f, 330f, SENS);                      // Y para cima: 330 está acima de 300
        assertEquals(30f * SENS, d.pitchDeltaDeg(), 1e-5f, "pitch aumenta: a câmera sobe e olha para baixo");
        assertEquals(0f, d.yawDeltaDeg(), 1e-5f);
    }

    @Test
    void segundoDedoNaoAssumeACamera() {
        LookDrag d = new LookDrag();
        assertTrue(d.start(1, 100f, 300f));
        assertFalse(d.start(2, 200f, 300f), "a câmera já é do dedo 1");
        assertFalse(d.drag(2, 260f, 300f, SENS), "o dedo 2 não mexe na câmera");
        assertEquals(0f, d.yawDeltaDeg(), 1e-5f);
    }

    @Test
    void soltarOutroDedoNaoInterrompeOArrasto() {
        LookDrag d = new LookDrag();
        d.start(1, 100f, 300f);
        d.start(2, 200f, 300f);
        d.end(2);
        assertTrue(d.isActive());
        assertTrue(d.owns(1));
        assertTrue(d.drag(1, 110f, 300f, SENS));
    }

    @Test
    void soltarODedoDaCameraLiberaOProximo() {
        LookDrag d = new LookDrag();
        d.start(1, 100f, 300f);
        d.end(1);
        assertFalse(d.isActive());
        assertTrue(d.start(3, 150f, 200f));
    }

    @Test
    void deltasSaoAplicadosUmaVez() {
        LookDrag d = new LookDrag();
        d.start(1, 100f, 300f);
        d.drag(1, 120f, 300f, SENS);
        d.consumeDeltas();
        assertEquals(0f, d.yawDeltaDeg(), 1e-5f);
        d.drag(1, 120f, 300f, SENS);                      // sem movimento novo: nada a aplicar
        assertEquals(0f, d.yawDeltaDeg(), 1e-5f);
    }
}
