package com.semlimites.hud;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.PolygonRegion;
import com.badlogic.gdx.graphics.g2d.PolygonSprite;
import com.badlogic.gdx.graphics.g2d.PolygonSpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

/**
 * Luneta (fuzil de precisão): ao mirar, o mundo é desenhado de novo com a câmera mais fechada num FBO; o círculo da
 * lente mostra esse zoom e o resto da tela escurece por fora. Moldura procedural: sem imagem (luneta.png não existe
 * no projeto), só o anel escuro e uma borda fina.
 *
 * Porta do sistema de mira enviado (Scope). A transição é suave: a lente cresce do centro e o zoom vai junto.
 */
public final class Scope {
    public static final float NORMAL_FOV = 67f;
    /** Raio da lente em fração da altura da tela. */
    private static final float LENS_R_FRAC = 0.357f;
    private static final float RATE = 9f;
    private static final int SEG = 72;

    /** Campo de visão para um zoom dado (ex.: 8x). */
    public static float zoomFov(float magnification) {
        return (float) (2.0 * Math.toDegrees(Math.atan(Math.tan(Math.toRadians(NORMAL_FOV / 2.0)) / Math.max(1f, magnification))));
    }

    /** 0 = sem luneta, 1 = luneta toda aberta. */
    public float t = 0f;

    private final PolygonSpriteBatch poly = new PolygonSpriteBatch();
    private FrameBuffer fbo;
    private TextureRegion fboRegion;
    private int fw, fh;

    public Scope() {
    }

    /** Se há luneta na tela (o render gasta a passada extra só quando precisa). */
    public boolean visible() { return t > 0.003f; }

    /** Avança a transição: entra quando {@code wanted}, sai ao largar a mira. */
    public void update(float dt, boolean wanted) {
        t += ((wanted ? 1f : 0f) - t) * Math.min(1f, dt * RATE);
        if (t < 0.001f && !wanted) t = 0f;
        if (t > 0.999f && wanted) t = 1f;
    }

    private static float ease(float x) { return x * x * (3f - 2f * x); }

    /** Raio da lente agora, em px, para uma tela de altura h. */
    public float lensRadiusPx(int h) { return LENS_R_FRAC * h * ease(t); }

    private void ensure(int w, int h) {
        if (fbo != null && fw == w && fh == h) return;
        if (fbo != null) fbo.dispose();
        fbo = new FrameBuffer(Pixmap.Format.RGBA8888, w, h, true);
        fboRegion = new TextureRegion(fbo.getColorBufferTexture());
        fboRegion.flip(false, true);   // o FBO sai de cabeça para baixo na textura
        fw = w;
        fh = h;
    }

    /** Começa a desenhar o mundo com zoom dentro do FBO da lente (o chamador ajusta a câmera). */
    public void beginLens(int w, int h) {
        ensure(w, h);
        fbo.begin();
    }

    public void endLens() {
        fbo.end();
    }

    /**
     * Desenha a lente (FBO) e o escurecimento por fora, em coordenadas de pixel da tela ({@code proj} de pixels).
     */
    public void drawLens(ShapeRenderer shapes, Matrix4 proj, int w, int h) {
        if (!visible() || fboRegion == null) return;
        float cx = w * 0.5f, cy = h * 0.5f, r = lensRadiusPx(h);
        float big = (float) Math.hypot(w, h);

        // escurecimento: anel do raio da lente até fora da tela
        shapes.setProjectionMatrix(proj);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 1f);
        for (int i = 0; i < SEG; i++) {
            float a0 = MathUtils.PI2 * i / SEG, a1 = MathUtils.PI2 * (i + 1) / SEG;
            float c0 = MathUtils.cos(a0), s0 = MathUtils.sin(a0), c1 = MathUtils.cos(a1), s1 = MathUtils.sin(a1);
            shapes.triangle(cx + r * c0, cy + r * s0, cx + r * c1, cy + r * s1, cx + big * c0, cy + big * s0);
            shapes.triangle(cx + r * c1, cy + r * s1, cx + big * c1, cy + big * s1, cx + big * c0, cy + big * s0);
        }
        shapes.end();

        // lente com o zoom do FBO
        float[] v = new float[(SEG + 1) * 2];
        short[] tri = new short[SEG * 3];
        v[0] = cx;
        v[1] = cy;
        for (int i = 0; i < SEG; i++) {
            float an = MathUtils.PI2 * i / SEG;
            v[2 + 2 * i] = cx + r * MathUtils.cos(an);
            v[3 + 2 * i] = cy + r * MathUtils.sin(an);
        }
        for (int i = 0; i < SEG; i++) {
            tri[3 * i] = 0;
            tri[3 * i + 1] = (short) (1 + i);
            tri[3 * i + 2] = (short) (1 + (i + 1) % SEG);
        }
        PolygonSprite lens = new PolygonSprite(new PolygonRegion(fboRegion, v, tri));
        poly.setProjectionMatrix(proj);
        poly.begin();
        lens.draw(poly);
        poly.end();

        // borda fina da lente
        float rim = Math.max(2f, 0.006f * h);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.05f, 0.05f, 0.05f, 1f);
        for (int i = 0; i < SEG; i++) {
            float a0 = MathUtils.PI2 * i / SEG, a1 = MathUtils.PI2 * (i + 1) / SEG;
            float c0 = MathUtils.cos(a0), s0 = MathUtils.sin(a0), c1 = MathUtils.cos(a1), s1 = MathUtils.sin(a1);
            shapes.triangle(cx + r * c0, cy + r * s0, cx + r * c1, cy + r * s1, cx + (r + rim) * c0, cy + (r + rim) * s0);
            shapes.triangle(cx + r * c1, cy + r * s1, cx + (r + rim) * c1, cy + (r + rim) * s1, cx + (r + rim) * c0, cy + (r + rim) * s0);
        }
        shapes.end();
    }

    public void dispose() {
        poly.dispose();
        if (fbo != null) fbo.dispose();
    }
}
