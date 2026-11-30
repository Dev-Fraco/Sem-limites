package com.semlimites.input;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SensitivityTest {
    @Test
    void padroes() {
        Sensitivity s = new Sensitivity();
        assertEquals(1f, s.multiplier(Sensitivity.Category.GERAL), 1e-6f);
        assertEquals(1f, s.multiplier(Sensitivity.Category.SEM_MIRA), 1e-6f);
        assertEquals(0.6f, s.multiplier(Sensitivity.Category.MIRA_2X), 1e-6f);
        assertEquals(0.35f, s.multiplier(Sensitivity.Category.MIRA_4X), 1e-6f);
        assertEquals(0.3f, s.multiplier(Sensitivity.Category.MIRA_8X), 1e-6f);
        assertEquals(1f, s.fireX, 1e-6f);
        assertEquals(1f, s.fireY, 1e-6f);
    }

    @Test
    void itensDaTela() {
        assertEquals(7, Sensitivity.NAMES.length);
        assertEquals("Sensibilidade de movimento", Sensitivity.NAMES[Sensitivity.ITEM_GERAL]);
        assertEquals("Sensi X (ao atirar)", Sensitivity.NAMES[Sensitivity.ITEM_SENSI_X]);
        assertEquals("Sensi Y (ao atirar)", Sensitivity.NAMES[Sensitivity.ITEM_SENSI_Y]);
    }

    @Test
    void itemLeEEscreveNaCategoriaCerta() {
        Sensitivity s = new Sensitivity();
        s.set(2, 0.9f);                                     // "2x"
        assertEquals(0.9f, s.multiplier(Sensitivity.Category.MIRA_2X), 1e-6f);
        s.set(4, 0.5f);                                     // "8x"
        assertEquals(0.5f, s.multiplier(Sensitivity.Category.MIRA_8X), 1e-6f);
        s.set(Sensitivity.ITEM_SENSI_X, 1.5f);
        assertEquals(1.5f, s.fireX, 1e-6f);
    }

    @Test
    void valoresLimitadosEntreZeroEDois() {
        Sensitivity s = new Sensitivity();
        s.set(Sensitivity.ITEM_GERAL, 9f);
        assertEquals(2f, s.get(Sensitivity.ITEM_GERAL), 1e-6f);
        s.set(Sensitivity.ITEM_SENSI_Y, -3f);
        assertEquals(0f, s.fireY, 1e-6f);
    }

    @Test
    void barraDe0A200() {
        Sensitivity s = new Sensitivity();
        assertEquals(100, s.toSlider(Sensitivity.ITEM_GERAL));
        assertEquals(2f, Sensitivity.fromSlider(250), 1e-6f);
        assertEquals(0f, Sensitivity.fromSlider(-5), 1e-6f);
        assertEquals(0.5f, Sensitivity.fromSlider(50), 1e-6f);
    }

    @Test
    void indiceInvalidoFalha() {
        Sensitivity s = new Sensitivity();
        assertThrows(IllegalArgumentException.class, () -> s.get(99));
    }

    @Test
    void resetVoltaAosPadroes() {
        Sensitivity s = new Sensitivity();
        s.set(Sensitivity.ITEM_GERAL, 0.2f);
        s.reset();
        assertEquals(1f, s.get(Sensitivity.ITEM_GERAL), 1e-6f);
    }
}
