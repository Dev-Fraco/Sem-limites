package com.semlimites.mira;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BotMiraTest {
    private static final float QUADRO = 1f / 60f;

    @Test
    void correndoTemVelocidadeConstanteEVaiEVem() {
        Random r = new Random(3);
        BotMira corre = new BotMira(BotMira.Tipo.CORRENDO, -35f, 35f, 44f);
        float x0 = corre.x();
        corre.passo(1f, r);
        assertEquals(5.5f, corre.x() - x0, 0.01f);
        assertEquals("Run", corre.clipe());

        int inversoes = 0, sinal = 1;
        float ultimo = corre.x();
        for (int i = 0; i < 60 * 30; i++) {
            corre.passo(QUADRO, r);
            if (Math.signum(corre.x() - ultimo) != sinal && Math.abs(corre.x() - ultimo) > 1e-6f) {
                sinal = -sinal;
                inversoes++;
            }
            ultimo = corre.x();
        }
        assertTrue(inversoes >= 2, "vai e volta nos limites: " + inversoes);
        assertTrue(corre.x() >= -35f - 1e-3f && corre.x() <= 35f + 1e-3f);
    }

    @Test
    void andandoEMaisLentoETemPausas() {
        Random r = new Random(3);
        BotMira anda = new BotMira(BotMira.Tipo.ANDANDO, -20f, 20f, 24f);
        float a0 = anda.x();
        anda.passo(1f, r);
        float passo = Math.abs(anda.x() - a0);
        assertTrue(passo < 5.5f && passo > 1.5f, "passo: " + passo);
        assertEquals("Walk", anda.clipe());

        int paradas = 0;
        boolean estava = false;
        for (int i = 0; i < 60 * 60; i++) {
            anda.passo(QUADRO, r);
            boolean emPausa = anda.clipe().equals("Idle");
            if (emPausa && !estava) paradas++;
            estava = emPausa;
        }
        assertTrue(paradas >= 2, "pausas em 60 s: " + paradas);
        assertTrue(anda.x() >= -20f - 1e-3f && anda.x() <= 20f + 1e-3f);
    }

    @Test
    void paradoNaoAndaEEncaraOJogador() {
        Random r = new Random(3);
        BotMira par = new BotMira(BotMira.Tipo.PARADO, -2f, 2f, 10f);
        float x0 = par.x();
        for (int i = 0; i < 600; i++) par.passo(QUADRO, r);
        assertEquals(x0, par.x(), 1e-6f);
        assertEquals("Idle", par.clipe());
        float ang = par.passo(0f, r);
        float esperado = (float) Math.atan2(0f - par.x(), 0f - par.z);   // mesmo ângulo, comparado por cosseno e seno
        assertEquals(Math.cos(esperado), Math.cos(ang), 1e-4);
        assertEquals(Math.sin(esperado), Math.sin(ang), 1e-4);
    }

    @Test
    void reiniciaNaPontaDaFaixaEORespawnEm25s() {
        Random r = new Random(3);
        BotMira corre = new BotMira(BotMira.Tipo.CORRENDO, -35f, 35f, 44f);
        for (int i = 0; i < 300; i++) corre.passo(QUADRO, r);
        corre.reinicia();
        assertEquals(-35f, corre.x(), 1e-6f);
        assertEquals(2.5f, BotMira.RESPAWN_SEG, 0f);
    }
}
