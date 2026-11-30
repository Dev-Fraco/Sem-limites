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
        float geral = s.degPerPx(Sensitivity.Category.GERAL);
        assertEquals(Sensitivity.BASE_DEG_PER_PX, geral, 1e-6f, "a geral é a base que o jogo já usava");
        assertTrue(s.degPerPx(Sensitivity.Category.PONTO_VERMELHO) < geral);
        assertTrue(s.degPerPx(Sensitivity.Category.MIRA_2X) < s.degPerPx(Sensitivity.Category.PONTO_VERMELHO));
        assertTrue(s.degPerPx(Sensitivity.Category.MIRA_4X) < s.degPerPx(Sensitivity.Category.MIRA_2X));
        assertTrue(s.degPerPx(Sensitivity.Category.SNIPER) < s.degPerPx(Sensitivity.Category.MIRA_4X));
    }

    @Test
    void sensibilidadeDeCadaCategoriaEIndependente() {
        Sensitivity s = new Sensitivity();
        s.set(Sensitivity.Category.SNIPER, 1f);
        assertEquals(Sensitivity.BASE_DEG_PER_PX, s.degPerPx(Sensitivity.Category.SNIPER), 1e-6f);
        assertEquals(0.55f, s.multiplier(Sensitivity.Category.MIRA_2X), 1e-6f, "as outras não mudaram");
        s.set(Sensitivity.Category.GERAL, 99f);
        assertEquals(2f, s.multiplier(Sensitivity.Category.GERAL), 1e-6f, "limitado a 2");
    }
}
