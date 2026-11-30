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

/** Configurações: escolhe entre editar o HUD e editar a sensibilidade. */
public class SettingsMenuScreen extends ScreenAdapter {
    private static final String[] LABELS = {"EDITAR HUD", "EDITAR SENSIBILIDADE", "VOLTAR"};

    private final Navigator game;
    private final OrthographicCamera cam = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(1280, 720, cam);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout glyph = new GlyphLayout();
    private final Rectangle[] buttons = new Rectangle[LABELS.length];
    private final Vector3 touch = new Vector3();

    private final InputAdapter input = new InputAdapter() {
        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            touch.set(screenX, screenY, 0f);
            viewport.unproject(touch);
            for (int i = 0; i < buttons.length; i++) {
                if (buttons[i].contains(touch.x, touch.y)) {
                    if (i == 0) game.showHudEditor();
                    else if (i == 1) game.showAimSettings();
                    else game.showLobby();
                    return true;
                }
            }
            return true;
        }

        @Override
        public boolean keyDown(int keycode) {
            if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
                game.showLobby();
                return true;
            }
            return false;
        }
    };

    public SettingsMenuScreen(Navigator game) {
        this.game = game;
        for (int i = 0; i < LABELS.length; i++) {
            buttons[i] = new Rectangle(70f, 460f - i * 90f, 460f, 66f);
        }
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
        shapes.setColor(0.94f, 0.80f, 0.12f, 1f);
        shapes.rect(70f, 690f, 460f, 4f);
        for (Rectangle b : buttons) {
            shapes.setColor(0.94f, 0.80f, 0.12f, 1f);
            shapes.rect(b.x, b.y, b.width, b.height);
        }
        shapes.end();
        batch.begin();
        font.getData().setScale(2.6f);
        font.setColor(1f, 1f, 1f, 1f);
        font.draw(batch, "CONFIGURACOES", 70f, 650f);
        font.getData().setScale(1.6f);
        for (int i = 0; i < buttons.length; i++) {
            glyph.setText(font, LABELS[i]);
            Rectangle b = buttons[i];
            font.setColor(new Color(0.05f, 0.05f, 0.05f, 1f));
            font.draw(batch, LABELS[i], b.x + (b.width - glyph.width) / 2f, b.y + (b.height + glyph.height) / 2f);
        }
        batch.end();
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
