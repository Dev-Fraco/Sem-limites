package com.semlimites.weapons;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecoilStateTest {
    @Test
    void cadaTiroSobeOCanoEMaisQueOTeto() {
        RecoilState r = new RecoilState();
        RecoilSpec spec = RecoilSpec.rifle();
        for (int i = 0; i < 40; i++) r.onShot(spec);
        assertTrue(r.pitchDeg() <= spec.maxPitchDeg + 1e-4f, "limite do acúmulo: " + r.pitchDeg());
        assertTrue(r.pitchDeg() > 0f, "o cano sobe");
    }

    @Test
    void retornaParaZeroSuavemente() {
        RecoilState r = new RecoilState();
        RecoilSpec spec = RecoilSpec.rifle();
        r.onShot(spec);
        float p0 = r.pitchDeg();
        r.update(1f / 60f, spec);
        assertTrue(r.pitchDeg() < p0 && r.pitchDeg() > 0f, "decai aos poucos, sem salto");
        for (int i = 0; i < 300; i++) r.update(1f / 60f, spec);
        assertEquals(0f, r.pitchDeg(), 1e-3f, "volta à posição inicial");
    }

    @Test
    void retornoIndependenteDoPassoDeTempo() {
        RecoilSpec spec = RecoilSpec.rifle();
        RecoilState a = new RecoilState(), b = new RecoilState();
        a.onShot(spec);
        b.onShot(spec);
        for (int i = 0; i < 60; i++) a.update(1f / 60f, spec);            // 60 quadros de 1/60
        for (int i = 0; i < 120; i++) b.update(1f / 120f, spec);          // 120 quadros de 1/120
        assertEquals(a.pitchDeg(), b.pitchDeg(), 1e-4f, "mesmo resultado com outro FPS");
        assertEquals(a.backM(), b.backM(), 1e-6f);
    }

    @Test
    void oscilacaoEDeterministica() {
        RecoilSpec spec = RecoilSpec.rifle();
        RecoilState a = new RecoilState(), b = new RecoilState();
        for (int i = 0; i < 12; i++) { a.onShot(spec); b.onShot(spec); }
        assertEquals(a.pitchDeg(), b.pitchDeg(), 0f);
        assertEquals(a.yawDeg(), b.yawDeg(), 0f);
    }

    @Test
    void armasDiferentesTemRecuoDiferente() {
        RecoilState rifle = new RecoilState(), sem = new RecoilState();
        rifle.onShot(RecoilSpec.rifle());
        sem.onShot(RecoilSpec.none());
        assertTrue(rifle.pitchDeg() > sem.pitchDeg() + 1f, "o rifle tem coice; a arma sem recuo não");
        assertEquals(0f, sem.pitchDeg(), 1e-6f);
    }

    @Test
    void recuoDoBracoEDaArmaParaTras() {
        RecoilState r = new RecoilState();
        RecoilSpec spec = RecoilSpec.rifle();
        r.onShot(spec);
        assertEquals(spec.backM, r.backM(), 1e-6f, "a arma recua na empunhadura a cada tiro");
    }
}
