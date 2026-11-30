package com.semlimites.input;

import com.badlogic.gdx.math.MathUtils;
import com.semlimites.weapons.WeaponCatalog;

import java.util.Arrays;

/**
 * Ajustes de sensibilidade e mira: a fonte única de todos os multiplicadores do arrasto.
 *
 * Vem do sistema de mira enviado (AimSettings, v11), com as categorias de mira que o jogo já usava (ponto vermelho,
 * 2x, 4x e sniper). Regras:
 *  - fora do tiro: vale a sensibilidade geral (andar, correr, girar a câmera);
 *  - mirando: vale também a categoria da mira (2x, 4x, ...), sem contar a geral duas vezes;
 *  - atirando: a geral não vale; só a sensibilidade X (horizontal) e Y (vertical) ao atirar;
 *  - fixos: horizontal, vertical e suavização (não aparecem na tela de ajustes).
 *  - por arma: multiplicador por categoria de arma e a abertura de cada uma das 9 armas.
 *
 * {@link #get(int)} e {@link #set(int, float)} usam os índices de {@link #NAMES} (tela de ajustes e salvamento).
 */
public final class Sensitivity {
    public enum Category { GERAL, PONTO_VERMELHO, MIRA_2X, MIRA_4X, SNIPER }

    /** Itens da tela de ajustes (ordem fixa, usada também para salvar). Escala da tela: 0 a 200 (= 0,0 a 2,0). */
    public static final String[] NAMES = {
            "Sensibilidade de movimento", "Ponto vermelho", "Mira 2x", "Mira 4x", "Luneta 6x (sniper)",
            "Abertura AKM", "Abertura AUG", "Abertura GROZA", "Abertura M16A4", "Abertura M416",
            "Abertura SCAR-L", "Abertura AWM", "Abertura M1014", "Abertura MAGNUM 357",
            "Sensi X (ao atirar)", "Sensi Y (ao atirar)"};
    public static final int ITEM_GERAL = 0;
    public static final int ITEM_ABERTURA_0 = 5;
    public static final int ITEM_SENSI_X = 14, ITEM_SENSI_Y = 15;

    private static final float MAX = 2f;

    private final float[] mult = new float[Category.values().length];
    private final float[] weaponCategory = new float[WeaponCatalog.Category.values().length];
    private final float[] openPct = new float[WeaponCatalog.COUNT];
    public float horizontal, vertical, smoothing, fireX, fireY;

    public Sensitivity() {
        reset();
    }

    /** Valores padrão (os do sistema de mira enviado). */
    public void reset() {
        set(Category.GERAL, 1f);
        set(Category.PONTO_VERMELHO, 0.8f);
        set(Category.MIRA_2X, 0.6f);
        set(Category.MIRA_4X, 0.35f);
        set(Category.SNIPER, 0.3f);
        horizontal = 1f;
        vertical = 0.85f;
        smoothing = 0.35f;
        fireX = 1f;
        fireY = 1f;
        Arrays.fill(weaponCategory, 1f);
        weaponCategory[WeaponCatalog.Category.PRECISAO.ordinal()] = 0.8f;
        Arrays.fill(openPct, 1f);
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

    /** Abertura da mira da arma i (1 = 100%). Guardada e mostrada na tela; o efeito ainda não foi definido. */
    public float openPct(int weapon) {
        return weapon >= 0 && weapon < openPct.length ? openPct[weapon] : 1f;
    }

    public void setOpenPct(int weapon, float v) {
        if (weapon >= 0 && weapon < openPct.length) openPct[weapon] = clamp(v);
    }

    /** Valor de um item da tela (0 a 2). */
    public float get(int item) {
        if (item == ITEM_GERAL) return multiplier(Category.GERAL);
        if (item >= 1 && item <= 4) return multiplier(Category.values()[item]);
        if (item >= ITEM_ABERTURA_0 && item < ITEM_SENSI_X) return openPct[item - ITEM_ABERTURA_0];
        if (item == ITEM_SENSI_X) return fireX;
        if (item == ITEM_SENSI_Y) return fireY;
        throw new IllegalArgumentException("item " + item);
    }

    public void set(int item, float v) {
        if (item == ITEM_GERAL) set(Category.GERAL, v);
        else if (item >= 1 && item <= 4) set(Category.values()[item], v);
        else if (item >= ITEM_ABERTURA_0 && item < ITEM_SENSI_X) setOpenPct(item - ITEM_ABERTURA_0, v);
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
