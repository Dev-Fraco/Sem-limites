package com.semlimites.weapons;

/**
 * Lista das 9 armas do jogo, na ordem da abertura de mira (AimSettings / {@link com.semlimites.input.Sensitivity}).
 *
 * Só os NOMES e a CATEGORIA estão aqui. Os números de dano, cadência, pente e alcance de cada arma ainda não foram
 * entregues: para as armas sem modelo, eles entram quando os dados chegarem. Hoje a única arma com dados e modelo
 * é o rifle de treino ({@link WeaponSpec#trainingRifle()}).
 *
 * A categoria é inferida do nome (ex.: M1014 é espingarda; AWM é precisão). Confirme com a tabela de vocês.
 */
public final class WeaponCatalog {
    private WeaponCatalog() {}

    /** Categorias de arma, na ordem do multiplicador por categoria da sensibilidade. */
    public enum Category { PISTOLA, REVOLVER, SUBMETRALHADORA, FUZIL, ESPINGARDA, PRECISAO }

    public static final String[] NAMES = {
            "AKM", "AUG", "GROZA", "M16A4", "M416", "SCAR-L", "AWM", "M1014", "MAGNUM 357"};
    public static final int COUNT = NAMES.length;

    private static final Category[] CATEGORY = {
            Category.FUZIL, Category.FUZIL, Category.FUZIL, Category.FUZIL, Category.FUZIL, Category.FUZIL,
            Category.PRECISAO, Category.ESPINGARDA, Category.REVOLVER};

    /** Categoria da arma i (0..8). Fora da faixa, fuzil. */
    public static Category category(int i) {
        return i >= 0 && i < COUNT ? CATEGORY[i] : Category.FUZIL;
    }

    /** Índice da arma pelo nome, ou -1. */
    public static int indexOf(String name) {
        for (int i = 0; i < COUNT; i++) if (NAMES[i].equals(name)) return i;
        return -1;
    }
}
