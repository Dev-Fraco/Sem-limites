package com.semlimites.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.semlimites.weapons.Sight;

/**
 * Retículas desenhadas pelo próprio jogo (formas originais, sem textura de terceiros). Ficam no centro da tela, que é
 * o ponto para onde a câmera aponta e onde o tiro sai. Ao mirar com ampliação, a retícula acompanha o alpha da
 * postura, então aparece suavemente.
 */
public final class Reticles {
    private Reticles() {}

    /**
     * Desenha a retícula de {@code sight} no centro (cx, cy), com escala {@code unit} e opacidade {@code alpha}.
     * Usa o {@link ShapeRenderer} fora de qualquer begin/end ativo.
     */
    public static void draw(ShapeRenderer shapes, Sight sight, float cx, float cy, float unit, float alpha,
                            float screenW, float screenH) {
        Color c = new Color(1f, 1f, 1f, alpha);
        switch (sight.reticle) {
            case DOT: {
                shapes.begin(ShapeRenderer.ShapeType.Filled);
                shapes.setColor(1f, 0.15f, 0.12f, alpha);
                shapes.circle(cx, cy, 4f * unit, 16);
                shapes.end();
                break;
            }
            case RING_DOT: {
                shapes.begin(ShapeRenderer.ShapeType.Line);
                shapes.setColor(c);
                shapes.circle(cx, cy, 22f * unit, 40);
                shapes.end();
                shapes.begin(ShapeRenderer.ShapeType.Filled);
                shapes.setColor(1f, 0.15f, 0.12f, alpha);
                shapes.circle(cx, cy, 2.5f * unit, 12);
                shapes.end();
                break;
            }
            case CROSS_TICKS: {
                shapes.begin(ShapeRenderer.ShapeType.Filled);
                shapes.setColor(c);
                shapes.rect(cx - 22f * unit, cy - 1f * unit, 44f * unit, 2f * unit);
                shapes.rect(cx - 1f * unit, cy - 22f * unit, 2f * unit, 44f * unit);
                for (float d = 8f; d <= 20f; d += 6f) {                 // marcas de distância (mil)
                    shapes.rect(cx + d * unit - 0.5f * unit, cy - 3f * unit, 1f * unit, 6f * unit);
                    shapes.rect(cx - 3f * unit, cy - d * unit - 0.5f * unit, 6f * unit, 1f * unit);
                }
                shapes.end();
                break;
            }
            case SCOPE: {
                float r = Math.min(screenW, screenH) * 0.36f;
                shapes.begin(ShapeRenderer.ShapeType.Filled);
                shapes.setColor(0f, 0f, 0f, alpha);
                shapes.rect(0f, 0f, screenW, cy - r);                    // faixa de baixo
                shapes.rect(0f, cy + r, screenW, screenH - (cy + r));    // faixa de cima
                shapes.rect(0f, cy - r, cx - r, 2 * r);                  // lateral esquerda
                shapes.rect(cx + r, cy - r, screenW - (cx + r), 2 * r);  // lateral direita
                shapes.end();
                shapes.begin(ShapeRenderer.ShapeType.Line);
                shapes.setColor(c);
                shapes.circle(cx, cy, r, 64);
                shapes.line(cx - r, cy, cx + r, cy);
                shapes.line(cx, cy - r, cx, cy + r);
                shapes.end();
                break;
            }
            default: {  // CROSS: mira de ferro (cruz pequena)
                shapes.begin(ShapeRenderer.ShapeType.Filled);
                shapes.setColor(c);
                shapes.rect(cx - 12f * unit, cy - 1f * unit, 24f * unit, 2f * unit);
                shapes.rect(cx - 1f * unit, cy - 12f * unit, 2f * unit, 24f * unit);
                shapes.end();
                break;
            }
        }
    }
}
