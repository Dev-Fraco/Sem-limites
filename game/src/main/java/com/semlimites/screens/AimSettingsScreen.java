package com.semlimites.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.semlimites.input.Sensitivity;
import com.semlimites.settings.AimSettingsStore;

/**
 * Tela "Mira e sensibilidade": uma barra de 0 a 200 por item (100 = 1,0 = padrão). Ao voltar, os ajustes são salvos.
 * Porta do AimSettingsUi enviado, com o layout em duas colunas.
 */
public class AimSettingsScreen extends ScreenAdapter {
    private static final int ROWS = 8;
    private static final float COL_X[] = {60f, 680f};
    private static final float ROW_H = 60f, TOP_Y = 540f, BAR_W = 540f;

    private final Navigator game;
    private final Sensitivity sens = new Sensitivity();
    private final OrthographicCamera cam = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(1280, 720, cam);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout glyph = new GlyphLayout();
    private final Rectangle back = new Rectangle(60f, 40f, 240f, 56f);
    private final Rectangle reset = new Rectangle(340f, 40f, 260f, 56f);
    private final Vector3 touch = new Vector3();
    private int active = -1;

    private final InputAdapter input = new InputAdapter() {
        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            touch.set(screenX, screenY, 0f);
            viewport.unproject(touch);
            if (back.contains(touch.x, touch.y)) { voltar(); return true; }
            if (reset.contains(touch.x, touch.y)) { sens.reset(); return true; }
            active = itemAt(touch.x, touch.y);
            if (active >= 0) setFrom(active, touch.x);
            return true;
        }

        @Override
        public boolean touchDragged(int screenX, int screenY, int pointer) {
            if (active < 0) return true;
            touch.set(screenX, screenY, 0f);
            viewport.unproject(touch);
            setFrom(active, touch.x);
            return true;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            active = -1;
            return true;
        }

        @Override
        public boolean keyDown(int keycode) {
            if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) { voltar(); return true; }
            return false;
        }
    };

    public AimSettingsScreen(Navigator game) {
        this.game = game;
        AimSettingsStore.load(sens);
    }

    private static float barX(int item) {
        return COL_X[item < ROWS ? 0 : 1];
    }

    private static float barY(int item) {
        return TOP_Y - (item % ROWS) * ROW_H;
    }

    /** Índice do item cuja barra está sob o toque (com folga vertical), ou -1. */
    private static int itemAt(float x, float y) {
        for (int i = 0; i < Sensitivity.NAMES.length; i++) {
            float bx = barX(i), by = barY(i) - 6f;
            if (x >= bx - 12f && x <= bx + BAR_W + 12f && y >= by - 16f && y <= by + 30f) return i;
        }
        return -1;
    }

    private void setFrom(int item, float x) {
        float f = (x - barX(item)) / BAR_W;
        int s = Math.round(f * 200f);
        sens.set(item, Sensitivity.fromSlider(s));
    }

    private void voltar() {
        AimSettingsStore.save(sens);
        game.showLobby();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.03f, 0.03f, 0.04f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        shapes.setProjectionMatrix(cam.combined);
        batch.setProjectionMatrix(cam.combined);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < Sensitivity.NAMES.length; i++) {
            float bx = barX(i), by = barY(i);
            shapes.setColor(0.16f, 0.16f, 0.18f, 1f);
            shapes.rect(bx, by, BAR_W, 14f);
            float f = Math.min(1f, sens.get(i) / 2f);
            shapes.setColor(i == active ? new Color(1f, 0.92f, 0.4f, 1f) : new Color(0.94f, 0.80f, 0.12f, 1f));
            shapes.rect(bx, by, BAR_W * f, 14f);
            shapes.setColor(1f, 1f, 1f, 1f);
            shapes.rect(bx + BAR_W * f - 3f, by - 6f, 6f, 26f);
        }
        shapes.setColor(0.94f, 0.80f, 0.12f, 1f);
        shapes.rect(back.x, back.y, back.width, back.height);
        shapes.setColor(0.22f, 0.22f, 0.25f, 1f);
        shapes.rect(reset.x, reset.y, reset.width, reset.height);
        shapes.end();

        batch.begin();
        font.getData().setScale(2.2f);
        font.setColor(1f, 1f, 1f, 1f);
        font.draw(batch, "MIRA E SENSIBILIDADE", 60f, 690f);
        font.getData().setScale(1.1f);
        font.setColor(0.7f, 0.7f, 0.7f, 1f);
        font.draw(batch, "Arraste a barra: 0 a 200 (100 = padrao). Ao atirar valem so X e Y.", 60f, 652f);
        for (int i = 0; i < Sensitivity.NAMES.length; i++) {
            float bx = barX(i), by = barY(i);
            font.getData().setScale(1.2f);
            font.setColor(0.9f, 0.9f, 0.9f, 1f);
            font.draw(batch, Sensitivity.NAMES[i], bx, by + 40f);
            font.setColor(0.94f, 0.80f, 0.12f, 1f);
            font.draw(batch, String.valueOf(sens.toSlider(i)), bx + BAR_W + 22f, by + 14f);
        }
        font.getData().setScale(1.6f);
        drawCentered("VOLTAR", back, new Color(0.05f, 0.05f, 0.05f, 1f));
        drawCentered("RESTAURAR PADROES", reset, new Color(1f, 1f, 1f, 1f));
        batch.end();
    }

    private void drawCentered(String text, Rectangle r, Color c) {
        glyph.setText(font, text);
        font.setColor(c);
        font.draw(batch, text, r.x + (r.width - glyph.width) / 2f, r.y + (r.height + glyph.height) / 2f);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        shapes.dispose();
        batch.dispose();
        font.dispose();
    }
}
