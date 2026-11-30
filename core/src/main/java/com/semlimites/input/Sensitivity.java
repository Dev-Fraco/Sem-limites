package com.semlimites.input;

import com.badlogic.gdx.math.MathUtils;
import com.semlimites.weapons.WeaponCatalog;

import java.util.Arrays;

/**
 * Ajustes de sensibilidade: a fonte única de todos os multiplicadores do arrasto.
 *
 * Itens da tela (Configurações > Editar sensibilidade): movimento, sem mira, 2x, 4x, 8x, Sensi X e Sensi Y.
 *  - fora da mira: vale a sensibilidade de movimento;
 *  - mirando: vale a categoria da mira (sem mira, 2x, 4x ou 8x), sem contar a de movimento duas vezes;
 *  - atirando: a de movimento não vale; só a Sensi X (horizontal) e a Sensi Y (vertical). Quanto maior, mais sensível;
 *  - horizontal, vertical e suavização são fixos (não aparecem na tela).
 *
 * Ponto vermelho e holográfica usam a categoria "sem mira" (não têm ampliação).
 * {@link #get(int)} e {@link #set(int, float)} usam os índices de {@link #NAMES}.
 */
public final class Sensitivity {
    /** Categorias de mira. A ordem é a dos índices 1 a 4 da tela (ver {@link #get}). */
    public enum Category { GERAL, SEM_MIRA, MIRA_2X, MIRA_4X, MIRA_8X }

    /** Itens da tela, na ordem (também usada para salvar). Escala da tela: 0 a 200 (= 0,0 a 2,0). */
    public static final String[] NAMES = {
            "Sensibilidade de movimento", "Sem mira", "2x", "4x", "8x",
            "Sensi X (ao atirar)", "Sensi Y (ao atirar)"};
    public static final int ITEM_GERAL = 0;
    public static final int ITEM_SENSI_X = 5, ITEM_SENSI_Y = 6;

    private static final float MAX = 2f;

    private final float[] mult = new float[Category.values().length];
    private final float[] weaponCategory = new float[WeaponCatalog.Category.values().length];
    public float horizontal, vertical, smoothing, fireX, fireY;

    public Sensitivity() {
        reset();
    }

    /** Valores padrão. */
    public void reset() {
        set(Category.GERAL, 1f);
        set(Category.SEM_MIRA, 1f);
        set(Category.MIRA_2X, 0.6f);
        set(Category.MIRA_4X, 0.35f);
        set(Category.MIRA_8X, 0.3f);
        horizontal = 1f;
        vertical = 0.85f;
        smoothing = 0.35f;
        fireX = 1f;
        fireY = 1f;
        Arrays.fill(weaponCategory, 1f);
        weaponCategory[WeaponCatalog.Category.PRECISAO.ordinal()] = 0.8f;
    }

    /** Multiplicador da categoria de mira, entre 0 e 2. */
    public void set(Category c, float multiplier) {
        mult[c.ordinal()] = clamp(multiplier);
    }

    public float multiplier(Category c) {
        return mult[c.ordinal()];
    }

    /** Multiplicador da categoria de arma (ordem de {@link WeaponCatalog.Category}). */
    public float weaponCategory(WeaponCatalog.Category c) {
        return weaponCategory[c.ordinal()];
    }

    public void setWeaponCategory(WeaponCatalog.Category c, float multiplier) {
        weaponCategory[c.ordinal()] = clamp(multiplier);
    }

    /** Valor de um item da tela (0 a 2). */
    public float get(int item) {
        if (item == ITEM_GERAL) return multiplier(Category.GERAL);
        if (item >= 1 && item <= 4) return multiplier(Category.values()[item]);
        if (item == ITEM_SENSI_X) return fireX;
        if (item == ITEM_SENSI_Y) return fireY;
        throw new IllegalArgumentException("item " + item);
    }

    public void set(int item, float v) {
        if (item == ITEM_GERAL) set(Category.GERAL, v);
        else if (item >= 1 && item <= 4) set(Category.values()[item], v);
        else if (item == ITEM_SENSI_X) fireX = clamp(v);
        else if (item == ITEM_SENSI_Y) fireY = clamp(v);
        else throw new IllegalArgumentException("item " + item);
    }

    /** Valor do item na escala da barra da tela (0 a 200). */
    public int toSlider(int item) {
        return Math.round(get(item) * 100f);
    }

    /** Converte a posição da barra (0 a 200) para o valor do jogo. */
    public static float fromSlider(int s) {
        return MathUtils.clamp(s, 0, 200) / 100f;
    }

    private static float clamp(float v) {
        return MathUtils.clamp(v, 0f, MAX);
    }
}
