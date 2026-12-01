package com.semlimites.hud;

import com.badlogic.gdx.math.MathUtils;

import java.util.EnumMap;
import java.util.Map;

/**
 * Posição e tamanho de cada controle em uma tela de largura {@code w} e altura {@code h} (pixels, origem embaixo à
 * esquerda, paisagem). Todos os controles são círculos (o desenho é um disco com transparência externa).
 *
 * As medidas são relativas à altura: {@code u = h / 720}, limitado entre 0,8 e 1,6. Tudo é ancorado às bordas, então
 * a folga entre os controles se mantém quando a proporção da tela muda. Há testes que conferem a sobreposição em
 * várias resoluções.
 */
public final class HudLayout {
    /** Círculo de um controle: centro e raio em pixels. */
    public static final class Spot {
        public final float cx, cy, r;

        Spot(float cx, float cy, float r) {
            this.cx = cx;
            this.cy = cy;
            this.r = r;
        }

        public boolean contains(float x, float y) {
            float dx = x - cx, dy = y - cy;
            return dx * dx + dy * dy <= r * r;
        }
    }

    /** Retângulo em pixels (x, y do canto inferior esquerdo). */
    public static final class Rect {
        public final float x, y, w, h;

        Rect(float x, float y, float w, float h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        public boolean contains(float px, float py) {
            return px >= x && px <= x + w && py >= y && py <= y + h;
        }
    }

    /** Ordem de teste de toque: os círculos não se sobrepõem, então a ordem só importa em caso de empate. */
    private static final ButtonId[] ORDER = {
            ButtonId.FIRE, ButtonId.AIM, ButtonId.JUMP, ButtonId.RELOAD, ButtonId.SWAP, ButtonId.RUN,
            ButtonId.CROUCH, ButtonId.PRONE, ButtonId.BACKPACK, ButtonId.WALL, ButtonId.GRENADE, ButtonId.MEDKIT,
            ButtonId.PICK_BOX, ButtonId.PICK_WEAPON, ButtonId.PICK_AMMO, ButtonId.INTERACT};

    public final float width, height, unit;
    public final float joyCx, joyCy, joyR;
    public final Rect back;
    private final Map<ButtonId, Spot> spots = new EnumMap<>(ButtonId.class);
    private final Map<ButtonId, Float> alphas = new EnumMap<>(ButtonId.class);
    private final HudCustom custom;

    private HudLayout(float w, float h, HudCustom custom) {
        this.width = w;
        this.height = h;
        this.custom = custom;
        this.unit = MathUtils.clamp(h / 720f, 0.8f, 1.6f);
        float u = unit;
        float m = 26f * u;

        HudCustom.Item jy = custom == null ? null : custom.get(ButtonId.JOYSTICK);
        joyR = 115f * u * (jy == null ? 1f : jy.scale);
        joyCx = jy == null ? m + joyR : jy.nx * w;
        joyCy = jy == null ? m + joyR : jy.ny * h;
        if (jy != null) alphas.put(ButtonId.JOYSTICK, jy.alpha);

        // bloco da esquerda: analógico, correr e a postura (agachar, deitar) acima dele
        spot(ButtonId.RUN, m + 316f * u, m + 115f * u, 56f * u);
        spot(ButtonId.CROUCH, m + 60f * u, m + 310f * u, 48f * u);
        spot(ButtonId.PRONE, m + 172f * u, m + 310f * u, 48f * u);

        // bloco da direita: atirar é o principal; mirar acima dele; pular, recarregar e troca à esquerda
        float fireR = 89f * u;
        spot(ButtonId.FIRE, w - m - fireR, m + fireR, fireR);
        spot(ButtonId.AIM, w - m - 59f * u, m + 261f * u, 59f * u);
        spot(ButtonId.JUMP, w - m - 260f * u, m + 80f * u, 60f * u);
        spot(ButtonId.RELOAD, w - m - 260f * u, m + 208f * u, 56f * u);
        spot(ButtonId.SWAP, w - m - 388f * u, m + 80f * u, 52f * u);

        // região superior: utilidades, alinhadas à direita
        float topY = h - m - 48f * u;
        spot(ButtonId.BACKPACK, w - m - 48f * u, topY, 48f * u);
        spot(ButtonId.WALL, w - m - 156f * u, topY, 48f * u);
        spot(ButtonId.GRENADE, w - m - 264f * u, topY, 48f * u);
        spot(ButtonId.MEDKIT, w - m - 372f * u, topY, 48f * u);
        spot(ButtonId.INTERACT, w - m - 480f * u, topY, 48f * u);

        // coleta: três controles independentes, em linha, na base entre o correr e a troca rápida. Se a tela é estreita
        // demais para caber ali, a linha sobe para o meio da tela (fora do trecho do analógico e do tiro).
        float r = 48f * u, gap = 8f * u;
        float rowHalf = 112f * u + r;                       // do centro ao lado externo do controle da ponta
        Spot run = spots.get(ButtonId.RUN), swap = spots.get(ButtonId.SWAP);
        boolean cabeNaBase = w / 2f - rowHalf >= run.cx + run.r + gap
                && w / 2f + rowHalf <= swap.cx - swap.r - gap;
        float pickY = cabeNaBase ? m + 80f * u : m + 330f * u;
        spot(ButtonId.PICK_BOX, w / 2f - 112f * u, pickY, r);
        spot(ButtonId.PICK_WEAPON, w / 2f, pickY, r);
        spot(ButtonId.PICK_AMMO, w / 2f + 112f * u, pickY, r);

        back = new Rect(20f * u, h - 72f * u, 170f * u, 52f * u);
    }

    /** Posiciona um controle no padrão, ou na personalização (posição, tamanho e opacidade) se houver. */
    private void spot(ButtonId id, float cx, float cy, float r) {
        HudCustom.Item it = custom == null ? null : custom.get(id);
        if (it != null) {
            spots.put(id, new Spot(it.nx * width, it.ny * height, r * it.scale));
            alphas.put(id, it.alpha);
        } else {
            spots.put(id, new Spot(cx, cy, r));
        }
    }

    public static HudLayout of(float width, float height) {
        return of(width, height, null);
    }

    /** Layout com a personalização do HUD (null = padrão). */
    public static HudLayout of(float width, float height, HudCustom custom) {
        if (width <= 0f || height <= 0f) throw new IllegalArgumentException("tela sem tamanho");
        return new HudLayout(width, height, custom);
    }

    /** Círculo do analógico (centro e raio). */
    public Spot joystickSpot() {
        return new Spot(joyCx, joyCy, joyR);
    }

    /** Opacidade do controle (1 = normal). */
    public float alpha(ButtonId id) {
        Float a = alphas.get(id);
        return a == null ? 1f : a;
    }

    public Spot spot(ButtonId id) {
        Spot s = spots.get(id);
        if (s == null) throw new IllegalArgumentException("sem posição: " + id);
        return s;
    }

    /** Primeiro botão de círculo sob o ponto, ou null. */
    public ButtonId buttonAt(float x, float y) {
        for (ButtonId id : ORDER) {
            if (spots.get(id).contains(x, y)) return id;
        }
        return null;
    }

    /** Zona do analógico: um pouco maior que a base, para o dedo não precisar ser exato. */
    public boolean inJoystickZone(float x, float y) {
        float dx = x - joyCx, dy = y - joyCy, r = joyR * 1.15f;
        return dx * dx + dy * dy <= r * r;
    }

    /** Metade direita da tela (sem os controles): a área de arrastar a câmera. */
    public boolean inLookZone(float x) {
        return x >= width * 0.35f;
    }

    /** Ids na ordem em que aparecem na tela (para testes e para desenhar). */
    public static ButtonId[] allButtons() {
        return ButtonId.values();
    }
}
