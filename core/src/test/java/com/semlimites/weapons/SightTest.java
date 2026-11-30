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
        float geral = s.multiplier(Sensitivity.Category.GERAL);
        assertEquals(1f, geral, 1e-6f, "a geral é a base que o jogo já usava");
        assertTrue(s.multiplier(Sensitivity.Category.PONTO_VERMELHO) < geral);
        assertTrue(s.multiplier(Sensitivity.Category.MIRA_2X) < s.multiplier(Sensitivity.Category.PONTO_VERMELHO));
        assertTrue(s.multiplier(Sensitivity.Category.MIRA_4X) < s.multiplier(Sensitivity.Category.MIRA_2X));
        assertTrue(s.multiplier(Sensitivity.Category.SNIPER) < s.multiplier(Sensitivity.Category.MIRA_4X));
    }

    @Test
    void sensibilidadeDeCadaCategoriaEIndependente() {
        Sensitivity s = new Sensitivity();
        s.set(Sensitivity.Category.SNIPER, 1f);
        assertEquals(1f, s.multiplier(Sensitivity.Category.SNIPER), 1e-6f);
        assertEquals(0.6f, s.multiplier(Sensitivity.Category.MIRA_2X), 1e-6f, "as outras não mudaram");
        s.set(Sensitivity.Category.GERAL, 99f);
        assertEquals(2f, s.multiplier(Sensitivity.Category.GERAL), 1e-6f, "limitado a 2");
    }
}
