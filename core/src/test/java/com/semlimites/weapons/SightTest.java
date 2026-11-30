package com.semlimites.weapons;

import com.semlimites.input.Sensitivity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SightTest {
    @Test
    void campoDeVisaoDiminuiComAAmpliacao() {
        Sight[] ordem = {Sight.NONE, Sight.X2, Sight.X4, Sight.SNIPER};
        for (int i = 1; i < ordem.length; i++) {
            assertTrue(ordem[i].fovAimDeg < ordem[i - 1].fovAimDeg, ordem[i] + " fecha mais que " + ordem[i - 1]);
            assertTrue(ordem[i].magnification > ordem[i - 1].magnification);
        }
    }

    @Test
    void miraDeFerroNaoEOptica() {
        assertFalse(Sight.NONE.optic);
        assertEquals(1f, Sight.NONE.magnification, 0f);
        assertTrue(Sight.RED_DOT.optic && Sight.HOLO.optic && Sight.X2.optic && Sight.X4.optic && Sight.SNIPER.optic);
    }

    @Test
    void cadaTipoTemReticulaPropria() {
        assertEquals(Sight.Reticle.CROSS, Sight.NONE.reticle);
        assertEquals(Sight.Reticle.DOT, Sight.RED_DOT.reticle);
        assertEquals(Sight.Reticle.RING_DOT, Sight.HOLO.reticle);
        assertEquals(Sight.Reticle.CROSS_TICKS, Sight.X2.reticle);
        assertEquals(Sight.Reticle.SCOPE, Sight.SNIPER.reticle);
    }

    @Test
    void sensibilidadeMenorParaMirasMaisAmpliadas() {
        Sensitivity s = new Sensitivity();
        float movimento = s.multiplier(Sensitivity.Category.GERAL);
        assertEquals(1f, movimento, 1e-6f, "o movimento é a base");
        assertTrue(s.multiplier(Sensitivity.Category.SEM_MIRA) <= movimento + 1e-6f);
        assertTrue(s.multiplier(Sensitivity.Category.MIRA_2X) < s.multiplier(Sensitivity.Category.SEM_MIRA));
        assertTrue(s.multiplier(Sensitivity.Category.MIRA_4X) < s.multiplier(Sensitivity.Category.MIRA_2X));
        assertTrue(s.multiplier(Sensitivity.Category.MIRA_8X) < s.multiplier(Sensitivity.Category.MIRA_4X));
    }

    @Test
    void cadaSightUsaACategoriaDaSuaAmpliacao() {
        assertEquals(Sensitivity.Category.SEM_MIRA, Sight.NONE.sensitivity);
        assertEquals(Sensitivity.Category.SEM_MIRA, Sight.RED_DOT.sensitivity, "sem ampliação");
        assertEquals(Sensitivity.Category.MIRA_2X, Sight.X2.sensitivity);
        assertEquals(Sensitivity.Category.MIRA_4X, Sight.X4.sensitivity);
        assertEquals(Sensitivity.Category.MIRA_8X, Sight.SNIPER.sensitivity);
    }

    @Test
    void sensibilidadeDeCadaCategoriaEIndependente() {
        Sensitivity s = new Sensitivity();
        s.set(Sensitivity.Category.MIRA_8X, 1f);
        assertEquals(1f, s.multiplier(Sensitivity.Category.MIRA_8X), 1e-6f);
        assertEquals(0.6f, s.multiplier(Sensitivity.Category.MIRA_2X), 1e-6f, "as outras não mudaram");
        s.set(Sensitivity.Category.GERAL, 99f);
        assertEquals(2f, s.multiplier(Sensitivity.Category.GERAL), 1e-6f, "limitado a 2");
    }
}
