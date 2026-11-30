package com.semlimites.input;

import com.semlimites.weapons.WeaponCatalog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AimControllerTest {
    private static final float DT = 1f / 60f;
    /** Graus por pixel na tela de 720 px, com tudo em 100% (4 rad por altura). */
    private static final float DEG_PER_PX_720 = (float) (AimController.BASE_RAD_PER_SCREEN * 180.0 / Math.PI / 720.0);

    /** Soma o giro de vários quadros depois de um único arrasto (o acumulador entrega tudo, com o tempo). */
    private static float[] soma(AimController a, Sensitivity s, float yawPx, float pitchPx, int frames,
                                boolean aiming, Sensitivity.Category sight, WeaponCatalog.Category arma,
                                boolean firing, float screenH) {
        a.addPixels(yawPx, pitchPx);
        float yaw = 0f, pitch = 0f;
        for (int i = 0; i < frames; i++) {
            a.update(DT, screenH, s, aiming, sight, arma, firing);
            yaw += a.yawDeg();
            pitch += a.pitchDeg();
        }
        return new float[]{yaw, pitch};
    }

    private static float[] parado(AimController a, Sensitivity s, float yawPx, float pitchPx) {
        return soma(a, s, yawPx, pitchPx, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, false, 720f);
    }

    @Test
    void arrastoTodoChegaComASuavizacao() {
        Sensitivity s = new Sensitivity();
        float[] r = parado(new AimController(), s, 100f, 0f);
        // yaw: 100 px × escala × horizontal (1,0); a soma converge para o total
        assertEquals(100f * DEG_PER_PX_720, r[0], 0.05f);
    }

    @Test
    void sinalDoYawEPitchSegueAEntrada() {
        Sensitivity s = new Sensitivity();
        float[] r = parado(new AimController(), s, -50f, 40f);
        assertTrue(r[0] < 0f, "yaw segue o sinal do arrasto (já com o sinal do rig)");
        assertTrue(r[1] > 0f, "pitch positivo = olhando para baixo");
    }

    @Test
    void verticalTemOSeuMultiplicador() {
        Sensitivity s = new Sensitivity();
        float[] r = parado(new AimController(), s, 0f, 100f);
        assertEquals(100f * DEG_PER_PX_720 * s.vertical, r[1], 0.05f);
    }

    @Test
    void escalaNormalizadaPelaAlturaDaTela() {
        Sensitivity s = new Sensitivity();
        float[] r720 = soma(new AimController(), s, 100f, 0f, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, false, 720f);
        float[] r1080 = soma(new AimController(), s, 100f, 0f, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, false, 1080f);
        assertEquals(r720[0] * 720f / 1080f, r1080[0], 0.05f, "a mesma distância na tela dá o mesmo ângulo");
    }

    @Test
    void ametralhadoraNaoAplicaAGeralAoAtirar() {
        Sensitivity s = new Sensitivity();
        s.set(Sensitivity.Category.GERAL, 0.5f);
        float[] andando = soma(new AimController(), s, 100f, 0f, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, false, 720f);
        float[] atirando = soma(new AimController(), s, 100f, 0f, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, true, 720f);
        assertEquals(andando[0] * 2f, atirando[0], 0.05f, "ao atirar, a geral (0,5) não vale; só X e Y");
    }

    @Test
    void sensiXYSoValemAoAtirar() {
        Sensitivity s = new Sensitivity();
        s.fireX = 0.5f;
        float[] atirando = soma(new AimController(), s, 100f, 0f, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, true, 720f);
        float[] semTiro = soma(new AimController(), s, 100f, 0f, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, false, 720f);
        assertEquals(semTiro[0] * 0.5f, atirando[0], 0.05f, "X = 50% ao atirar");
        s.fireY = 0.5f;
        float[] subindo = soma(new AimController(), s, 0f, 100f, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, true, 720f);
        float[] pitchParado = soma(new AimController(), s, 0f, 100f, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, false, 720f);
        assertEquals(pitchParado[1] * 0.5f, subindo[1], 0.05f, "Y = 50% ao atirar");
    }

    @Test
    void miraCategoriaSoValeAoMirar() {
        Sensitivity s = new Sensitivity();
        float[] semMirar = soma(new AimController(), s, 100f, 0f, 300, false, Sensitivity.Category.MIRA_2X, WeaponCatalog.Category.FUZIL, false, 720f);
        float[] mirando = soma(new AimController(), s, 100f, 0f, 300, true, Sensitivity.Category.MIRA_2X, WeaponCatalog.Category.FUZIL, false, 720f);
        assertEquals(semMirar[0] * s.multiplier(Sensitivity.Category.MIRA_2X), mirando[0], 0.05f);
    }

    @Test
    void geralNaoContaDuasVezesAoMirarComAGeral() {
        Sensitivity s = new Sensitivity();
        float[] r = soma(new AimController(), s, 100f, 0f, 300, true, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, false, 720f);
        assertEquals(100f * DEG_PER_PX_720, r[0], 0.05f, "mira de ferro: só a geral, uma vez");
    }

    @Test
    void categoriaDaArmaMultiplica() {
        Sensitivity s = new Sensitivity();
        float[] fuzil = parado(new AimController(), s, 100f, 0f);
        float[] precisao = soma(new AimController(), s, 100f, 0f, 300, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.PRECISAO, false, 720f);
        assertEquals(fuzil[0] * 0.8f, precisao[0], 0.05f);
    }

    @Test
    void limpaOAcumulador() {
        Sensitivity s = new Sensitivity();
        AimController a = new AimController();
        a.addPixels(500f, 0f);
        a.clear();
        float[] r = soma(a, s, 0f, 0f, 60, false, Sensitivity.Category.GERAL, WeaponCatalog.Category.FUZIL, false, 720f);
        assertEquals(0f, r[0], 1e-6f);
    }
}
