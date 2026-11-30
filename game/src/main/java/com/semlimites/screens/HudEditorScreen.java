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
import com.semlimites.hud.ButtonId;
import com.semlimites.hud.HudCustom;
import com.semlimites.hud.HudInput;
import com.semlimites.hud.HudLayout;
import com.semlimites.hud.MobileHud;
import com.semlimites.settings.HudCustomStore;

/**
 * Editar HUD: arraste qualquer controle (inclusive o analógico) para onde quiser. O painel do topo tem os controles
 * deslizantes de tamanho e de opacidade do controle selecionado. Salvar guarda no aparelho; a tela de treino usa o
 * mesmo layout.
 *
 * Pixels da tela; origem embaixo à esquerda. Tocar em um controle o seleciona e o arrasta.
 */
public class HudEditorScreen extends ScreenAdapter {
    private static final String[] NOMES = {
            "Analogico", "Correr", "Pular", "Agachar", "Deitar", "Atirar", "Mirar", "Recarregar", "Troca rapida",
            "Parede", "Granada", "Kit medico", "Mochila", "Pegar caixa", "Pegar arma", "Pegar municao"};

    private final Navigator game;
    private final HudCustom custom = HudCustomStore.load();
    private final OrthographicCamera cam = new OrthographicCamera();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout glyph = new GlyphLayout();
    private final MobileHud mobileHud = new MobileHud();
    private final MobileHud.Look[] looks = new MobileHud.Look[ButtonId.values().length];

    private int w = 1280, h = 720;
    private HudLayout layout, defaults;
    private HudInput idle;
    private ButtonId selected;
    private boolean dragging;
    private float grabDx, grabDy;
    private int slider = -1;            // 0 = tamanho, 1 = opacidade
    private float sliderX, sliderW;
    private float panelX, panelTop, panelW;
    private float saveX, saveY, saveW, saveH, resetX;

    private final InputAdapter input = new InputAdapter() {
        @Override
        public boolean touchDown(int x, int y, int pointer, int button) {
            onDown(x, h - y);
            return true;
        }

        @Override
        public boolean touchDragged(int x, int y, int pointer) {
            onDrag(x, h - y);
            return true;
        }

        @Override
        public boolean touchUp(int x, int y, int pointer, int button) {
            dragging = false;
            slider = -1;
            return true;
        }

        @Override
        public boolean keyDown(int keycode) {
            if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
                salvarEVoltar();
                return true;
            }
            return false;
        }
    };

    public HudEditorScreen(Navigator game) {
        this.game = game;
        for (int i = 0; i < looks.length; i++) looks[i] = MobileHud.Look.NORMAL;
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
    }

    @Override
    public void resize(int width, int height) {
        w = Math.max(1, width);
        h = Math.max(1, height);
        cam.setToOrtho(false, w, h);
        defaults = HudLayout.of(w, h);
        // o que ainda está no padrão ganha entrada própria, para poder ser arrastado a partir da posição atual
        for (ButtonId id : ButtonId.values()) {
            if (custom.get(id) != null) continue;
            if (id == ButtonId.JOYSTICK) custom.put(id, defaults.joyCx / w, defaults.joyCy / h, 1f, 1f);
            else if (id.isCircleButton()) {
                HudLayout.Spot s = defaults.spot(id);
                custom.put(id, s.cx / w, s.cy / h, 1f, 1f);
            }
        }
        rebuild();
        panelW = Math.min(560f, w * 0.5f);
        panelX = (w - panelW) / 2f;
        panelTop = h - 10f;
        sliderX = panelX + 16f;
        sliderW = panelW - 32f;
        saveW = (panelW - 48f) / 2f;
        saveX = panelX + 16f;
        saveY = panelTop - 232f;
        saveH = 46f;
        resetX = saveX + saveW + 16f;
    }

    private void rebuild() {
        layout = HudLayout.of(w, h, custom);
        idle = new HudInput(layout);
    }

    private void onDown(float x, float y) {
        // painel
        if (y >= panelTop - 260f && y <= panelTop && x >= panelX && x <= panelX + panelW) {
            if (selected != null) {
                float yTamanho = panelTop - 100f, yOpacidade = panelTop - 152f;
                if (y >= yTamanho - 12f && y <= yTamanho + 26f) { slider = 0; setSlider(x); return; }
                if (y >= yOpacidade - 12f && y <= yOpacidade + 26f) { slider = 1; setSlider(x); return; }
            }
            if (y >= saveY && y <= saveY + saveH) {
                if (x >= saveX && x <= saveX + saveW) { salvarEVoltar(); return; }
                if (x >= resetX && x <= resetX + saveW) { custom.resetAll(); rebuild(); resize(w, h); selected = null; return; }
            }
            return;
        }
        // controles
        ButtonId id = layout.buttonAt(x, y);
        if (id == null && layout.inJoystickZone(x, y)) id = ButtonId.JOYSTICK;
        if (id == null) { selected = null; return; }
        selected = id;
        HudLayout.Spot s = id == ButtonId.JOYSTICK ? layout.joystickSpot() : layout.spot(id);
        grabDx = x - s.cx;
        grabDy = y - s.cy;
        dragging = true;
    }

    private void onDrag(float x, float y) {
        if (slider >= 0) { setSlider(x); return; }
        if (!dragging || selected == null) return;
        HudCustom.Item it = custom.get(selected);
        float alpha = it == null ? 1f : it.alpha, scale = it == null ? 1f : it.scale;
        custom.put(selected, (x - grabDx) / w, (y - grabDy) / h, scale, alpha);
        rebuild();
    }

    private void setSlider(float x) {
        float f = (x - sliderX) / sliderW;
        f = Math.max(0f, Math.min(1f, f));
        HudCustom.Item it = custom.get(selected);
        if (it == null) return;
        if (slider == 0) {
            float scale = HudCustom.MIN_SCALE + f * (HudCustom.MAX_SCALE - HudCustom.MIN_SCALE);
            custom.put(selected, it.nx, it.ny, scale, it.alpha);
        } else {
            float alpha = HudCustom.MIN_ALPHA + f * (1f - HudCustom.MIN_ALPHA);
            custom.put(selected, it.nx, it.ny, it.scale, alpha);
        }
        rebuild();
    }

    private void salvarEVoltar() {
        HudCustomStore.save(custom);
        game.showSettingsMenu();
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.03f, 0.03f, 0.04f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        cam.update();
        shapes.setProjectionMatrix(cam.combined);
        batch.setProjectionMatrix(cam.combined);

        // a prévia usa o desenho real dos controles
        batch.begin();
        mobileHud.draw(batch, layout, idle, looks);
        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);
        if (selected != null) {
            shapes.setColor(1f, 0.9f, 0.2f, 1f);
            HudLayout.Spot s = selected == ButtonId.JOYSTICK ? layout.joystickSpot() : layout.spot(selected);
            shapes.circle(s.cx, s.cy, s.r + 4f, 48);
        }
        shapes.end();

        // painel do topo
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.8f);
        shapes.rect(panelX, panelTop - 260f, panelW, 260f);
        if (selected != null) {
            HudCustom.Item it = custom.get(selected);
            float f1 = (it.scale - HudCustom.MIN_SCALE) / (HudCustom.MAX_SCALE - HudCustom.MIN_SCALE);
            float f2 = (it.alpha - HudCustom.MIN_ALPHA) / (1f - HudCustom.MIN_ALPHA);
            drawBar(panelTop - 100f, f1);
            drawBar(panelTop - 152f, f2);
        }
        shapes.setColor(0.94f, 0.80f, 0.12f, 1f);
        shapes.rect(saveX, saveY, saveW, saveH);
        shapes.setColor(0.25f, 0.25f, 0.28f, 1f);
        shapes.rect(resetX, saveY, saveW, saveH);
        shapes.end();

        batch.begin();
        font.getData().setScale(1.6f);
        font.setColor(1f, 1f, 1f, 1f);
        font.draw(batch, "EDITAR HUD", panelX + 16f, panelTop - 18f);
        font.getData().setScale(1.2f);
        font.setColor(0.85f, 0.85f, 0.85f, 1f);
        font.draw(batch, selected == null ? "Toque em um controle para selecionar e arrastar"
                : "Selecionado: " + NOMES[selected.ordinal()], panelX + 16f, panelTop - 46f);
        if (selected != null) {
            font.draw(batch, "Tamanho", panelX + 16f, panelTop - 78f);
            font.draw(batch, "Opacidade", panelX + 16f, panelTop - 130f);
        }
        font.getData().setScale(1.5f);
        font.setColor(0.05f, 0.05f, 0.05f, 1f);
        drawCentered("SALVAR E VOLTAR", saveX, saveY, saveW, saveH);
        font.setColor(1f, 1f, 1f, 1f);
        drawCentered("RESTAURAR PADRAO", resetX, saveY, saveW, saveH);
        batch.end();
    }

    private void drawBar(float y, float f) {
        shapes.setColor(0.2f, 0.2f, 0.22f, 1f);
        shapes.rect(sliderX, y, sliderW, 14f);
        shapes.setColor(0.94f, 0.80f, 0.12f, 1f);
        shapes.rect(sliderX, y, sliderW * Math.max(0f, Math.min(1f, f)), 14f);
        shapes.setColor(1f, 1f, 1f, 1f);
        shapes.rect(sliderX + sliderW * Math.max(0f, Math.min(1f, f)) - 3f, y - 6f, 6f, 26f);
    }

    private void drawCentered(String text, float x, float y, float bw, float bh) {
        glyph.setText(font, text);
        font.draw(batch, text, x + (bw - glyph.width) / 2f, y + (bh + glyph.height) / 2f);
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
        mobileHud.dispose();
    }
}
