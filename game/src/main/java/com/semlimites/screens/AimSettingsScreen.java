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
import com.semlimites.settings.GameSettings;

/**
 * Configurações editáveis: sensibilidades (coluna da esquerda) e câmera (coluna da direita). Cada linha inteira
 * responde ao toque, e a barra acompanha o dedo. Os valores valem na hora, na sala de treino e na arena.
 */
public class AimSettingsScreen extends ScreenAdapter {
    private static final int SENS = GameSettings.SENS_COUNT;
    private static final float[] COL_X = {60f, 660f};
    private static final float ROW_H = 60f, TOP_Y = 540f, BAR_W = 470f;

    private final Navigator game;
    private final GameSettings settings = GameSettings.get();
    private final Sensitivity sens = settings.sensitivity();
    private final OrthographicCamera cam = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(1280, 720, cam);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout glyph = new GlyphLayout();
    private final Rectangle back = new Rectangle(60f, 40f, 240f, 56f);
    private final Rectangle reset = new Rectangle(340f, 40f, 300f, 56f);
    private final Vector3 touch = new Vector3();
    private int active = -1;

    private final InputAdapter input = new InputAdapter() {
        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            touch.set(screenX, screenY, 0f);
            viewport.unproject(touch);
            if (back.contains(touch.x, touch.y)) { voltar(); return true; }
            if (reset.contains(touch.x, touch.y)) {
                settings.resetAll();
                return true;
            }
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
    }

    /** Coluna e linha de um item: sensibilidades na esquerda (0 a 6), câmera na direita (7 a 10). */
    private static float barX(int item) {
        return COL_X[item < SENS ? 0 : 1];
    }

    private static float barY(int item) {
        int row = item < SENS ? item : item - SENS;
        return TOP_Y - row * ROW_H;
    }

    /** Índice do item sob o toque: a linha inteira conta (a barra fina é difícil de acertar no celular). */
    private static int itemAt(float x, float y) {
        for (int i = 0; i < GameSettings.ITEM_COUNT; i++) {
            float bx = barX(i), by = barY(i);
            if (x >= bx - 24f && x <= bx + BAR_W + 24f && y >= by - 22f && y <= by + ROW_H - 22f) return i;
        }
        return -1;
    }

    private void setFrom(int item, float x) {
        int s = Math.round((x - barX(item)) / BAR_W * 200f);
        s = Math.max(0, Math.min(200, s));
        if (item < SENS) sens.set(item, Sensitivity.fromSlider(s));
        else settings.setCameraSlider(item - SENS, s);
    }

    private void voltar() {
        settings.save();
        game.showSettingsMenu();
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
        for (int i = 0; i < GameSettings.ITEM_COUNT; i++) {
            float bx = barX(i), by = barY(i);
            float f = i < SENS ? Math.min(1f, sens.get(i) / 2f) : settings.cameraSlider(i - SENS) / 200f;
            shapes.setColor(0.16f, 0.16f, 0.18f, 1f);
            shapes.rect(bx, by, BAR_W, 14f);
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
        font.draw(batch, "CONFIGURACOES", 60f, 690f);
        font.getData().setScale(1.1f);
        font.setColor(0.7f, 0.7f, 0.7f, 1f);
        font.draw(batch, "Arraste a barra (ou toque na linha). Os valores valem na hora, no treino e na arena.", 60f, 652f);
        font.getData().setScale(1.4f);
        font.setColor(0.94f, 0.80f, 0.12f, 1f);
        font.draw(batch, "SENSIBILIDADE", COL_X[0], 616f);
        font.draw(batch, "CAMERA E MURALHA", COL_X[1], 616f);
        for (int i = 0; i < GameSettings.ITEM_COUNT; i++) {
            float bx = barX(i), by = barY(i);
            font.getData().setScale(1.2f);
            font.setColor(0.9f, 0.9f, 0.9f, 1f);
            font.draw(batch, label(i), bx, by + 40f);
            font.setColor(0.94f, 0.80f, 0.12f, 1f);
            font.draw(batch, value(i), bx + BAR_W + 16f, by + 14f);
        }
        font.getData().setScale(1.6f);
        drawCentered("VOLTAR", back, new Color(0.05f, 0.05f, 0.05f, 1f));
        drawCentered("RESTAURAR PADROES", reset, new Color(1f, 1f, 1f, 1f));
        batch.end();
    }

    private static String label(int i) {
        return i < SENS ? Sensitivity.NAMES[i] : GameSettings.CAMERA_NAMES[i - SENS];
    }

    private String value(int i) {
        if (i < SENS) return String.valueOf(sens.toSlider(i));
        int c = i - SENS;
        return String.format(java.util.Locale.ROOT, "%.2f", settings.camera(c)) + GameSettings.CAMERA_UNITS[c];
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
