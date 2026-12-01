package com.semlimites.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import net.mgsx.gltf.scene3d.scene.SceneManager;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.semlimites.camera.AimZoom;
import com.semlimites.camera.ThirdPersonRig;
import com.semlimites.character.CharacterAssets;
import com.semlimites.character.CharacterRig;
import com.semlimites.combat.Capsule;
import com.semlimites.combat.SkeletonLayout;
import com.semlimites.combat.ShotResolver;
import com.semlimites.hud.Reticles;
import com.semlimites.hud.Scope;
import com.semlimites.input.AimController;
import com.semlimites.input.Sensitivity;
import com.semlimites.mira.AimCoordinator;
import com.semlimites.mira.ArenaTargets;
import com.semlimites.mira.BotMira;
import com.semlimites.settings.AimSettingsStore;
import com.semlimites.settings.GameSettings;
import com.semlimites.weapons.RecoilState;
import com.semlimites.weapons.Sight;
import com.semlimites.weapons.WeaponCatalog;
import com.semlimites.weapons.WeaponSpec;
import com.semlimites.weapons.WeaponState;
import com.semlimites.world.Colliders;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Arena de mira: três alvos que param, andam e correm (BotMira), para treinar a mira com os três modos, as miras e a
 * sensibilidade. Você fica parado no centro e gira com o arrasto da metade direita da tela.
 *
 * Controles (tela virtual 1280x720): arraste na metade direita para mirar; FOGO e MIRAR nos botões de baixo à direita;
 * MODO troca PADRAO / PRECISO AO MIRAR / CONTROLE TOTAL; MIRA troca a mira; ZERAR limpa os números; RECARREGAR.
 *
 * Alvo: cada bot tem 200 de vida. Morto, some e volta depois de 2,5 s (RESPAWN_SEG). Os alvos são cápsulas (o
 * personagem definitivo ainda não foi aprovado); o rifle de treino é a única arma com dados.
 */
public class AimArenaScreen extends ScreenAdapter {
    private static final float RANGE_M = 150f;
    private static final float EYE_M = 1.6f;
    private static final float TORSO_M = 1.2f;

    private enum Role { NONE, LOOK, FIRE, AIM }
    private enum Action { MODO, MIRA, ZERAR, RECARREGAR, AJUSTES, VOLTAR }

    private final Navigator game;
    private final Sensitivity sens = GameSettings.get().sensitivity();   // a mesma das configurações: vale na hora
    private final AimController aim = new AimController();
    private final AimCoordinator coordinator = new AimCoordinator();
    private final ThirdPersonRig rig = new ThirdPersonRig();
    private final AimZoom aimZoom = new AimZoom();
    private final RecoilState recoil = new RecoilState();
    private final WeaponSpec spec = WeaponSpec.trainingRifle();
    private final WeaponState weapon = new WeaponState(spec);
    private final WeaponCatalog.Category weaponCat = WeaponCatalog.category(0);   // AKM (fuzil): única com modelo
    private final Colliders colliders = new Colliders();
    private final SceneManager sm = new SceneManager(80);                    // personagens (PBR), desenhados com o SceneManager
    private final CharacterRig[] rigs;
    private final List<Map<String, Vector3>> boneMaps = new ArrayList<>();
    private final List<List<Capsule>> capsules = new ArrayList<>();
    private final List<SkeletonLayout.Segment> segments = SkeletonLayout.standard();
    private final Scope scope = new Scope();
    private final Random sorteio = new Random();

    private final BotMira[] bots = {
            new BotMira(BotMira.Tipo.PARADO, -4f, -4f, 16f),
            new BotMira(BotMira.Tipo.PARADO, 4f, 4f, 16f)};
    private final ArenaTargets alvos = new ArenaTargets(bots.length, true);   // invencíveis: nunca morrem
    private final Vector3[] torsos = new Vector3[bots.length];
    private final boolean[] vivos = new boolean[bots.length];
    private final Vector3 feetAt = new Vector3();

    private final Vector3 camPos = new Vector3(0f, EYE_M, 0f);
    private final Vector3 fwd = new Vector3();
    private final Ray ray = new Ray();
    private final Vector3 touch = new Vector3();

    private final Sight[] sights = Sight.values();
    private final AimCoordinator.Mode[] modes = AimCoordinator.Mode.values();
    private int sightIndex = 0;
    private int modeIndex = 0;

    private boolean firedLast;
    private float lookYawPx, lookPitchPx;
    private String lastInfo = "";

    // entrada
    private final Map<Integer, Role> roles = new HashMap<>();
    private final Map<Integer, float[]> lastPos = new HashMap<>();

    // render
    private final OrthographicCamera hud = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(1280, 720, hud);
    private final OrthographicCamera pixelCam = new OrthographicCamera();
    private final PerspectiveCamera cam = new PerspectiveCamera(AimZoom.FOV_NORMAL_DEG, 1280f, 720f);
    private final Environment env = new Environment();
    private final ModelBatch modelBatch = new ModelBatch();
    private final ModelInstance floorInst;
    private final Model floorModel;
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout glyph = new GlyphLayout();

    private final Rectangle[] actionRects = new Rectangle[Action.values().length];
    private final Vector3 fireC = new Vector3(1150f, 110f, 0f), aimC = new Vector3(985f, 110f, 0f);
    private static final float FIRE_R = 78f, AIM_R = 62f;

    private final InputAdapter input = new InputAdapter() {
        @Override
        public boolean touchDown(int screenX, int screenY, int pointer, int button) {
            touch.set(screenX, screenY, 0f);
            viewport.unproject(touch);
            Action a = actionAt(touch.x, touch.y);
            if (a != null) {
                acao(a);
                roles.put(pointer, Role.NONE);
            } else if (dist(touch.x, touch.y, fireC.x, fireC.y) <= FIRE_R) {
                roles.put(pointer, Role.FIRE);
            } else if (dist(touch.x, touch.y, aimC.x, aimC.y) <= AIM_R) {
                roles.put(pointer, Role.AIM);
            } else if (touch.x >= 640f) {
                roles.put(pointer, Role.LOOK);
                lastPos.put(pointer, new float[]{screenX, screenY});
            } else {
                roles.put(pointer, Role.NONE);
            }
            return true;
        }

        @Override
        public boolean touchDragged(int screenX, int screenY, int pointer) {
            if (roles.get(pointer) != Role.LOOK) return true;
            float[] p = lastPos.get(pointer);
            if (p == null) return true;
            // dedo para a direita: yaw negativo (mesmo sinal do rig); dedo para baixo: pitch positivo
            lookYawPx += -(screenX - p[0]);
            lookPitchPx += screenY - p[1];
            p[0] = screenX;
            p[1] = screenY;
            return true;
        }

        @Override
        public boolean touchUp(int screenX, int screenY, int pointer, int button) {
            roles.remove(pointer);
            lastPos.remove(pointer);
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

    public AimArenaScreen(Navigator game) {
        this.game = game;
        rigs = new CharacterRig[bots.length];
        layoutButtons();

        env.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.45f, 0.45f, 0.48f, 1f));
        env.add(new DirectionalLight().set(0.85f, 0.82f, 0.75f, -0.4f, -1f, -0.35f));
        ModelBuilder mb = new ModelBuilder();
        long attrs = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        floorModel = mb.createBox(60f, 0.1f, 60f, new Material(ColorAttribute.createDiffuse(0.30f, 0.33f, 0.28f, 1f)), attrs);
        floorInst = new ModelInstance(floorModel, 0f, -0.05f, 0f);
        sm.environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.45f, 0.45f, 0.48f, 1f));
        sm.environment.add(new DirectionalLight().set(0.85f, 0.82f, 0.75f, -0.4f, -1f, -0.35f));
        sm.environment.add(new DirectionalLight().set(0.32f, 0.33f, 0.36f, 0.3f, -0.25f, 0.9f));
        CharacterAssets assets = CharacterAssets.get();          // o mesmo personagem do jogador
        for (int i = 0; i < bots.length; i++) {
            rigs[i] = new CharacterRig(assets);
            rigs[i].setRest();
            rigs[i].setPlacement(bots[i].x(), bots[i].z, 180f);
            rigs[i].update(0f, true);
            sm.addScene(rigs[i].scene);
            torsos[i] = new Vector3();
            boneMaps.add(new HashMap<>());
            capsules.add(new ArrayList<>());
        }
        reiniciaTodos();
    }

    private void layoutButtons() {
        float x = 30f, w = 300f, h = 52f;
        actionRects[Action.MODO.ordinal()] = new Rectangle(x, 640f, w, h);
        actionRects[Action.MIRA.ordinal()] = new Rectangle(x, 576f, w, h);
        actionRects[Action.ZERAR.ordinal()] = new Rectangle(x, 512f, w, h);
        actionRects[Action.RECARREGAR.ordinal()] = new Rectangle(x, 448f, w, h);
        actionRects[Action.AJUSTES.ordinal()] = new Rectangle(1000f, 640f, 250f, h);
        actionRects[Action.VOLTAR.ordinal()] = new Rectangle(1000f, 576f, 250f, h);
    }

    private Action actionAt(float x, float y) {
        for (Action a : Action.values()) {
            if (actionRects[a.ordinal()].contains(x, y)) return a;
        }
        return null;
    }

    private static float dist(float ax, float ay, float bx, float by) {
        return (float) Math.hypot(ax - bx, ay - by);
    }

    private void acao(Action a) {
        switch (a) {
            case MODO: modeIndex = (modeIndex + 1) % modes.length; break;
            case MIRA: sightIndex = (sightIndex + 1) % sights.length; break;
            case ZERAR: alvos.resetStats(); lastInfo = ""; break;
            case RECARREGAR: weapon.startReload(); break;
            case AJUSTES: game.showAimSettings(); break;
            case VOLTAR: game.showLobby(); break;
            default: break;
        }
    }

    private void reiniciaTodos() {
        for (int i = 0; i < bots.length; i++) bots[i].reinicia();
    }

    private Sight sight() { return sights[sightIndex]; }

    private AimCoordinator.Mode mode() { return modes[modeIndex]; }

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
        float dt = Math.min(delta, 1f / 20f);
        update(dt);
        draw();
    }

    private void update(float dt) {
        weapon.update(dt);
        boolean aimHeld = false, fireHeld = false;
        for (Role r : roles.values()) {
            if (r == Role.AIM) aimHeld = true;
            if (r == Role.FIRE) fireHeld = true;
        }
        boolean aimingOptic = aimHeld && sight().optic;

        // arrasto deste quadro -> graus (sensibilidade, suavização, X/Y ao atirar)
        aim.addPixels(lookYawPx, lookPitchPx);
        lookYawPx = lookPitchPx = 0f;
        aim.update(dt, Gdx.graphics.getHeight(), sens, aimHeld, sight().sensitivity, weaponCat, fireHeld);

        // alvos vivos entram na assistência (o AimAssist decide; em CONTROLE TOTAL nada é corrigido)
        int n = 0;
        for (int i = 0; i < bots.length; i++) {
            feetAt.set(bots[i].x(), 0f, bots[i].z);
            torsos[i].set(bots[i].x(), TORSO_M, bots[i].z);
            vivos[i] = alvos.alive(i);
            n++;
        }
        boolean pressed = fireHeld && !firedLast;
        firedLast = fireHeld;
        float yaw0 = rig.yawDeg(), pitch0 = rig.pitchDeg();
        AimCoordinator.Result ar = coordinator.updateAlvos(dt, mode(), aimingOptic, yaw0, pitch0,
                aim.yawDeg(), aim.pitchDeg(), fireHeld, pressed, torsos, vivos, n,
                colliders, camPos, RANGE_M, sight().magnification);
        rig.setOrientation(ar.yawDeg, ar.pitchDeg);

        recoil.update(dt, spec.recoil);
        rig.setKick(recoil.pitchDeg(), recoil.yawDeg());
        rig.forward(fwd);

        if (fireHeld && weapon.tryFire()) {
            recoil.onShot(spec.recoil);
            shoot();
        }

        for (int i = 0; i < bots.length; i++) {
            float ang = bots[i].passo(dt, sorteio);          // parado: vira para o jogador
            rigs[i].setPlacement(bots[i].x(), bots[i].z, MathUtils.radiansToDegrees * ang);
            rigs[i].update(dt, true);
            rigs[i].bonePositions(boneMaps.get(i));
            SkeletonLayout.build(boneMaps.get(i), segments, capsules.get(i));
        }
        sm.update(dt);

        aimZoom.updateTo(dt, aimHeld ? sight().fovAimDeg : AimZoom.FOV_NORMAL_DEG);
        scope.update(dt, aimHeld && sight() == Sight.SNIPER);
    }

    /** Um tiro: raio do centro da câmera contra os alvos vivos; vale o mais próximo. */
    private void shoot() {
        alvos.registerShot();
        ray.set(camPos, fwd);
        int melhor = -1;
        float melhorD = Float.MAX_VALUE;
        ShotResolver.Result melhorR = null;
        for (int i = 0; i < bots.length; i++) {
            if (!vivos[i]) continue;
            ShotResolver.Result r = ShotResolver.resolveCapsules(ray, RANGE_M, colliders, capsules.get(i));
            if (r.kind == ShotResolver.Kind.BODY) {
                float d = r.point.dst(camPos);
                if (d < melhorD) {
                    melhorD = d;
                    melhor = i;
                    melhorR = r;
                }
            }
        }
        if (melhor < 0) {
            lastInfo = "ERROU";
            return;
        }
        float dano = spec.damage * melhorR.region.multiplier;
        boolean abateu = alvos.registerHit(melhor, dano);
        vivos[melhor] = alvos.alive(melhor);
        lastInfo = abateu ? "ABATE: " + bots[melhor].tipo.name().toLowerCase()
                : melhorR.region.label + " -" + (int) dano;
    }

    private void draw() {
        int vw = viewport.getScreenWidth(), vh = viewport.getScreenHeight();
        float lensFov = AimZoom.FOV_NORMAL_DEG + (Scope.zoomFov(sight().magnification) - AimZoom.FOV_NORMAL_DEG) * scope.t;

        // 1) mundo com zoom dentro do FBO da luneta (só quando a luneta aparece)
        if (scope.visible()) {
            scope.beginLens(vw, vh);
            Gdx.gl.glClearColor(0.03f, 0.03f, 0.04f, 1f);
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
            renderWorld(lensFov, vw, vh);
            scope.endLens();
        }

        // 2) mundo normal + luneta + mira + HUD
        viewport.apply();
        Gdx.gl.glClearColor(0.03f, 0.03f, 0.04f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        renderWorld(aimZoom.fovDeg(), vw, vh);

        viewport.apply();
        pixelCam.setToOrtho(false, vw, vh);
        scope.drawLens(shapes, pixelCam.combined, vw, vh);

        viewport.apply();
        shapes.setProjectionMatrix(hud.combined);
        batch.setProjectionMatrix(hud.combined);
        boolean aiming = false;
        for (Role r : roles.values()) if (r == Role.AIM) aiming = true;
        boolean showReticle = sight() == Sight.NONE || aiming;
        if (showReticle) Reticles.draw(shapes, sight(), 640f, 360f, 1f, 1f, 1280f, 720f);
        drawButtons();
        drawText();
    }

    private void renderWorld(float fov, int vw, int vh) {
        cam.fieldOfView = fov;
        cam.viewportWidth = vw;
        cam.viewportHeight = vh;
        cam.near = 0.05f;
        cam.far = 300f;
        cam.position.set(camPos);
        cam.direction.set(fwd);
        cam.up.set(0f, 1f, 0f);
        cam.update();
        modelBatch.begin(cam);
        modelBatch.render(floorInst, env);
        modelBatch.end();
        sm.camera = cam;
        sm.render();                                     // personagens
    }

    private void drawButtons() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.94f, 0.80f, 0.12f, 1f);
        shapes.circle(fireC.x, fireC.y, FIRE_R, 48);
        shapes.setColor(0.25f, 0.45f, 0.85f, 1f);
        shapes.circle(aimC.x, aimC.y, AIM_R, 40);
        for (Action a : Action.values()) {
            Rectangle r = actionRects[a.ordinal()];
            shapes.setColor(a == Action.AJUSTES || a == Action.VOLTAR ? new Color(0.2f, 0.2f, 0.24f, 1f) : new Color(0.16f, 0.16f, 0.18f, 1f));
            shapes.rect(r.x, r.y, r.width, r.height);
        }
        shapes.end();
    }

    private void drawText() {
        batch.begin();
        font.setColor(1f, 1f, 1f, 1f);
        font.getData().setScale(1.4f);
        drawCentered("FOGO", fireC.x, fireC.y);
        drawCentered("MIRAR", aimC.x, aimC.y);
        font.getData().setScale(1.25f);
        String[] labels = {"MODO: " + mode().name().replace('_', ' '), "MIRA: " + sight().label,
                "ZERAR", "RECARREGAR", "AJUSTES DE MIRA", "VOLTAR"};
        for (int i = 0; i < labels.length; i++) {
            Rectangle r = actionRects[i];
            glyph.setText(font, labels[i]);
            font.draw(batch, labels[i], r.x + (r.width - glyph.width) / 2f, r.y + (r.height + glyph.height) / 2f);
        }
        font.getData().setScale(1.5f);
        font.setColor(0.95f, 0.95f, 0.95f, 1f);
        font.draw(batch, "ACERTOS " + alvos.hits + "   DANO " + (int) alvos.damageTotal + "   ABATES " + alvos.kills
                + "   TIROS " + alvos.shots + "   MUNICAO " + weapon.magazine() + "/" + weapon.reserve(), 350f, 700f);
        font.getData().setScale(1.2f);
        font.setColor(0.8f, 0.8f, 0.8f, 1f);
        font.draw(batch, lastInfo, 350f, 660f);
        batch.end();
    }

    private void drawCentered(String text, float cx, float cy) {
        glyph.setText(font, text);
        font.setColor(0.05f, 0.05f, 0.05f, 1f);
        font.draw(batch, text, cx - glyph.width / 2f, cy + glyph.height / 2f);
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
        modelBatch.dispose();
        floorModel.dispose();
        sm.dispose();
        for (CharacterRig r : rigs) if (r != null) r.dispose();
        scope.dispose();
    }
}
