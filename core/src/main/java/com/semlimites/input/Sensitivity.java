package com.semlimites.input;

import com.badlogic.gdx.math.MathUtils;

/**
 * Sensibilidade do arrasto da câmera, por categoria. A base é {@link #BASE_DEG_PER_PX} (a mesma sensibilidade que o
 * jogo já usava); cada categoria é um multiplicador independente. Não há duplicação: a sensibilidade geral é a base.
 *
 * Categorias: geral (mira de ferro e câmera fora da mira), ponto vermelho (também a holográfica), mira 2x, mira 4x,
 * sniper e câmera livre (girar a câmera enquanto ATIRAR está pressionado, sem MIRAR).
 */
public final class Sensitivity {
    /** Sensibilidade base do arrasto (graus por pixel): o valor que a câmera já usava. */
    public static final float BASE_DEG_PER_PX = 0.18f;

    public enum Category { GERAL, PONTO_VERMELHO, MIRA_2X, MIRA_4X, SNIPER, CAMERA_LIVRE }

    private final float[] mult = new float[Category.values().length];

    public Sensitivity() {
        set(Category.GERAL, 1f);
        set(Category.PONTO_VERMELHO, 0.8f);
        set(Category.MIRA_2X, 0.55f);
        set(Category.MIRA_4X, 0.4f);
        set(Category.SNIPER, 0.3f);
        set(Category.CAMERA_LIVRE, 0.9f);
    }

    /** Multiplicador da categoria, entre 0,05 e 2. */
    public void set(Category c, float multiplier) {
        mult[c.ordinal()] = MathUtils.clamp(multiplier, 0.05f, 2f);
    }

    public float multiplier(Category c) {
        return mult[c.ordinal()];
    }

    /** Graus por pixel para a categoria. */
    public float degPerPx(Category c) {
        return BASE_DEG_PER_PX * mult[c.ordinal()];
    }
}
