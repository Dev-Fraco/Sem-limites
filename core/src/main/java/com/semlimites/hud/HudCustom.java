package com.semlimites.hud;

import java.util.EnumMap;
import java.util.Map;

/**
 * Personalização do HUD (Configurações > Editar HUD): para cada controle, posição (fração da tela, 0 a 1), tamanho
 * (multiplicador do padrão) e opacidade. Quem não tem entrada usa o layout padrão. O analógico é {@link ButtonId#JOYSTICK}.
 *
 * Serializa para texto ("ID nx ny escala opacidade;...") para ser salvo no aparelho.
 */
public final class HudCustom {
    public static final float MIN_SCALE = 0.5f, MAX_SCALE = 1.8f, MIN_ALPHA = 0.15f;

    /** Um controle personalizado. */
    public static final class Item {
        public float nx, ny, scale, alpha;

        Item(float nx, float ny, float scale, float alpha) {
            this.nx = nx;
            this.ny = ny;
            this.scale = scale;
            this.alpha = alpha;
        }
    }

    private final Map<ButtonId, Item> items = new EnumMap<>(ButtonId.class);

    /** Item do controle, ou null se ele está no padrão. */
    public Item get(ButtonId id) {
        return items.get(id);
    }

    /** Define (ou troca) a personalização de um controle. Valores são limitados. */
    public void put(ButtonId id, float nx, float ny, float scale, float alpha) {
        items.put(id, new Item(clamp(nx, 0.02f, 0.98f), clamp(ny, 0.02f, 0.98f),
                clamp(scale, MIN_SCALE, MAX_SCALE), clamp(alpha, MIN_ALPHA, 1f)));
    }

    /** Volta um controle ao padrão. */
    public void reset(ButtonId id) {
        items.remove(id);
    }

    /** Volta tudo ao padrão. */
    public void resetAll() {
        items.clear();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public HudCustom copy() {
        HudCustom c = new HudCustom();
        for (Map.Entry<ButtonId, Item> e : items.entrySet()) {
            Item i = e.getValue();
            c.items.put(e.getKey(), new Item(i.nx, i.ny, i.scale, i.alpha));
        }
        return c;
    }

    /** Texto salvo: uma linha por controle, separadas por ';'. */
    public String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<ButtonId, Item> e : items.entrySet()) {
            Item i = e.getValue();
            if (sb.length() > 0) sb.append(';');
            sb.append(e.getKey().name()).append(' ').append(i.nx).append(' ').append(i.ny)
                    .append(' ').append(i.scale).append(' ').append(i.alpha);
        }
        return sb.toString();
    }

    /** Lê o texto salvo. Linhas inválidas são ignoradas. */
    public static HudCustom parse(String text) {
        HudCustom c = new HudCustom();
        if (text == null || text.isEmpty()) return c;
        for (String linha : text.split(";")) {
            String[] p = linha.trim().split(" ");
            if (p.length != 5) continue;
            try {
                ButtonId id = ButtonId.valueOf(p[0]);
                c.put(id, Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3]), Float.parseFloat(p[4]));
            } catch (IllegalArgumentException e) {
                // nome ou número inválido: ignora a linha
            }
        }
        return c;
    }

    static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
