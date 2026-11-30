package com.semlimites.weapons;

/**
 * Parâmetros de recuo de uma arma. Cada arma tem os seus; não há um recuo único para todas.
 *
 * - {@code verticalDeg}: subida do cano e da mira a cada tiro (graus).
 * - {@code horizontalDeg}: deriva lateral a cada tiro (graus). O sinal alterna de forma determinística.
 * - {@code backM}: quanto a arma recua na empunhadura a cada tiro (m). O braço e o ombro absorvem pelo IK.
 * - {@code returnPerS}: taxa de retorno à posição inicial (1/s). Retorno exponencial, independente do FPS.
 * - {@code oscillationDeg}: amplitude da oscilação de cada tiro (graus), também determinística.
 * - {@code maxPitchDeg}: teto do acúmulo vertical, para a rajada não levantar o cano sem limite.
 */
public final class RecoilSpec {
    public final float verticalDeg, horizontalDeg, backM, returnPerS, oscillationDeg, maxPitchDeg;

    public RecoilSpec(float verticalDeg, float horizontalDeg, float backM, float returnPerS,
                      float oscillationDeg, float maxPitchDeg) {
        if (returnPerS <= 0f || maxPitchDeg <= 0f) throw new IllegalArgumentException("recuo inválido");
        this.verticalDeg = verticalDeg;
        this.horizontalDeg = horizontalDeg;
        this.backM = backM;
        this.returnPerS = returnPerS;
        this.oscillationDeg = oscillationDeg;
        this.maxPitchDeg = maxPitchDeg;
    }

    /** Sem recuo (armas sem recuo configurado). */
    public static RecoilSpec none() {
        return new RecoilSpec(0f, 0f, 0f, 1f, 0f, 1f);
    }

    /** Rifle de treino: recuo vertical moderado, pouca deriva, retorno rápido. */
    public static RecoilSpec rifle() {
        return new RecoilSpec(1.6f, 0.5f, 0.02f, 7f, 0.25f, 6f);
    }
}
