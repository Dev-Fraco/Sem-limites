package com.semlimites.hud;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import com.semlimites.hud.ButtonId;
import com.semlimites.hud.HudInput;
import com.semlimites.hud.HudLayout;

/**
 * Desenho dos 16 controles do HUD a partir dos PNGs de {@code assets/runtime/hud}. Cada PNG é um recurso próprio
 * (uma textura por arquivo, sem atlas), com a transparência original. Não há texto sobre os botões.
 *
 * Estados visuais: NORMAL, PRESSED (dedo sobre o controle ou estado ativo), DISABLED (sem item ou ação não
 * permitida agora), BUSY (ação em andamento: recarga, cura, carga da granada). O desenho é só uma escala leve e um
 * escurecimento; o disco e a transparência não mudam.
 */
public final class MobileHud implements Disposable {
    public enum Look { NORMAL, PRESSED, DISABLED, BUSY }

    /** Arquivo de cada controle, na ordem de {@link ButtonId}. */
    private static final String[] FILES = {
            "01_joystick.png", "02_correr.png", "03_pular.png", "04_agachar.png", "05_deitar.png",
            "06_atirar.png", "07_mirar.png", "08_recarregar.png", "09_troca_rapida.png", "10_parede_protecao.png",
            "11_granada.png", "12_kit_medico.png", "13_mochila.png", "14_pegar_item_1_caixa.png",
            "15_pegar_item_2_arma.png", "16_pegar_item_3_municao.png", "17_interagir.png"};

    private final Texture[] textures = new Texture[FILES.length];
    private float timeS;

    public MobileHud() {
        for (int i = 0; i < FILES.length; i++) {
            Texture t = new Texture(Gdx.files.internal("hud/" + FILES[i]), true);
            t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            textures[i] = t;
        }
    }

    public Texture texture(ButtonId id) {
        return textures[id.ordinal()];
    }

    /**
     * Desenha o analógico (base fixa, com a parte móvel no centro) e os controles de círculo.
     */
    public void draw(SpriteBatch batch, HudLayout layout, HudInput input, Look[] looks) {
        Color prev = batch.getColor().cpy();
        timeS += Gdx.graphics.getDeltaTime();
        float pulse = 0.5f + 0.5f * (float) Math.sin(timeS * 7f);
        // analógico: a base fica fixa; a parte central acompanha o dedo, limitada pelo raio
        float r = layout.joyR;
        float joyA = layout.alpha(ButtonId.JOYSTICK);
        batch.setColor(1f, 1f, 1f, joyA);
        batch.draw(texture(ButtonId.JOYSTICK), layout.joyCx - r, layout.joyCy - r, 2f * r, 2f * r);
        float kx = input.joyX(), ky = input.joyY();
        if (kx != 0f || ky != 0f) {
            float kr = r * 0.5f;
            batch.setColor(1f, 1f, 1f, 0.9f * joyA);
            batch.draw(texture(ButtonId.JOYSTICK), layout.joyCx + kx * r * 0.5f - kr, layout.joyCy + ky * r * 0.5f - kr, 2f * kr, 2f * kr);
        }
        for (ButtonId id : ButtonId.values()) {
            if (!id.isCircleButton()) continue;
            HudLayout.Spot s = layout.spot(id);
            Look look = looks[id.ordinal()];
            float scale = look == Look.PRESSED ? 0.93f : 1f;
            float alpha;
            float tint;
            switch (look) {
                case DISABLED: alpha = 0.4f; tint = 0.5f; break;
                case BUSY: alpha = 0.45f + 0.45f * pulse; tint = 1f; break;
                case PRESSED: alpha = 1f; tint = 0.8f; break;
                default: alpha = 1f; tint = 1f; break;
            }
            batch.setColor(tint, tint, tint, alpha * layout.alpha(id));
            float d = 2f * s.r * scale;
            batch.draw(texture(id), s.cx - d / 2f, s.cy - d / 2f, d, d);
        }
        batch.setColor(prev);
    }

    /** Retângulo do botão "USAR KIT" no painel da mochila (x, y, w, h). */
    public static float[] panelUseKit(float w, float h, float u) {
        float pw = 520f * u, ph = 460f * u;
        float px = (w - pw) / 2f, py = (h - ph) / 2f;
        return new float[]{px + 40f * u, py + 150f * u, pw - 80f * u, 64f * u};
    }

    /** Retângulo do botão "FECHAR" no painel da mochila. */
    public static float[] panelClose(float w, float h, float u) {
        float pw = 520f * u, ph = 460f * u;
        float px = (w - pw) / 2f, py = (h - ph) / 2f;
        return new float[]{px + 40f * u, py + 40f * u, pw - 80f * u, 64f * u};
    }

    /** Painel da mochila: retângulo do fundo (x, y, w, h). */
    public static float[] panelBox(float w, float h, float u) {
        float pw = 520f * u, ph = 460f * u;
        return new float[]{(w - pw) / 2f, (h - ph) / 2f, pw, ph};
    }

    @Override
    public void dispose() {
        for (Texture t : textures) t.dispose();
    }
}
