package com.semlimites.screens;

import com.badlogic.gdx.Gdx;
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
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.semlimites.anim.LocomotionMachine;
import com.semlimites.camera.BodyFacing;
import com.semlimites.camera.CameraCollision;
import com.semlimites.camera.ThirdPersonRig;
import com.semlimites.character.CharacterAssets;
import com.semlimites.character.CharacterRig;
import com.semlimites.combat.BodyRegion;
import com.semlimites.combat.Capsule;
import com.semlimites.combat.ShotResolver;
import com.semlimites.combat.SkeletonLayout;
import com.semlimites.input.LookDrag;
import com.semlimites.input.VirtualJoystick;
import com.semlimites.training.TrainingBot;
import com.semlimites.weapons.HoldPose;
import com.semlimites.weapons.WeaponSpec;
import com.semlimites.weapons.WeaponState;
import com.semlimites.world.CircleMover;
import com.semlimites.world.Colliders;
import net.mgsx.gltf.scene3d.scene.Scene;
import net.mgsx.gltf.scene3d.scene.SceneManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sala de treinamento com o personagem humanoide real (módulo :character, gdx-gltf).
 * Jogador: controlado pelo analógico, gira com a câmera, colide com o cenário, anda, corre, pula, mantém os pés no
 * chão. Bot: segunda instância do mesmo modelo, parado em pose de repouso, invencível, com hitboxes por osso.
 * Cenário e munição continuam como antes. A versão com cápsula continua disponível (fallback).
 */
public class CharacterTrainingScreen extends ScreenAdapter {
    static final float EYE_M = 1.5f;
    static final float WALK_MS = 1.6f;
    static final float RUN_MS = 4.2f;
    static final float ARENA_HALF_M = 28f;
    static final float BOT_Z_M = 20f;
    static final float LOOK_SENS = 0.18f;
    /** Ponteiro usado pelo teste de fumaça para arrastar a câmera (não é um dedo real). */
    private static final int SMOKE_POINTER = 4242;
    private static final int NO_POINTER = -1;
    static final float POPUP_S = 1.2f;
    static final float RANGE_M = 150f;

    private final Navigator game;
    private final PerspectiveCamera cam = new PerspectiveCamera(67f, 1280f, 720f);
    private final OrthographicCamera hud = new OrthographicCamera();
    private final SceneManager sm;
    private final Environment env;
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout glyph = new GlyphLayout();

    private final List<Model> roomModels = new ArrayList<>();
    private final Colliders colliders = new Colliders();
    private final CircleMover mover = new CircleMover(0.35f);
    private final CameraCollision cameraCollision = new CameraCollision();
    private final ThirdPersonRig rig = new ThirdPersonRig();
    /** Corpo do jogador: gira com a câmera só enquanto o botão CORRER estiver pressionado. */
    private final BodyFacing body = new BodyFacing(0f);
    private final LookDrag look = new LookDrag();
    private final VirtualJoystick joystick = new VirtualJoystick(110f, 0.15f);
    private final WeaponState weapon = new WeaponState(WeaponSpec.trainingRifle());
    private final TrainingBot bot = new TrainingBot();
    private final LocomotionMachine loco = new LocomotionMachine();

    private final CharacterRig player;
    private final CharacterRig botRig;
    private final List<Capsule> botCapsules = new ArrayList<>();
    private final List<SkeletonLayout.Segment> segments = SkeletonLayout.standard();
    private final Map<String, Vector3> bones = new HashMap<>();

    /** Posição inicial do jogador: ao lado da linha de tiro, para não esconder o bot atrás de si. */
    private final Vector3 playerPos = new Vector3(-2f, 0f, -4f);
    private final Vector3 before = new Vector3();
    private final Vector3 pivot = new Vector3();
    private final Vector3 camPos = new Vector3();
    private final Vector3 fwd = new Vector3();
    private final Vector3 camRight = new Vector3();
    private final Vector3 camFwd = new Vector3();
    private final Vector3 bodyFwd = new Vector3();
    private final Vector3 bodyRight = new Vector3();
    private final Vector3 vel = new Vector3();
    private final Vector3 projected = new Vector3();
    private final Ray ray = new Ray();

    private final Rectangle backBtn = new Rectangle();
    private final Rectangle fireBtn = new Rectangle();
    private final Rectangle reloadBtn = new Rectangle();
    private final Rectangle sprintBtn = new Rectangle();
    private final Rectangle jumpBtn = new Rectangle();
    private final Vector2 joyCenter = new Vector2();
    private final Vector2 joyKnob = new Vector2();

    private int joyPointer = NO_POINTER, sprintPointer = NO_POINTER, firePointer = NO_POINTER;
    private boolean jumpRequested;
    /** Entrada simulada (teste de fumaça): substitui o analógico real enquanto ativa. */
    private boolean smokeActive;
    private float smokeX, smokeY;
    /** Botão CORRER simulado (teste de fumaça). */
    private boolean smokeSprint;

    private final Array<Popup> popups = new Array<>();
    private String lastInfo = "";
    private int frames;
    private float elapsed;
    private LocomotionMachine.State lastState;
    private float jumpMaxFootM = -1f;
    private float lastJumpMaxFootM = 0f;

    private static final class Popup {
        final String text;
        final Vector3 at;
        float timeS = POPUP_S;
        Popup(String text, Vector3 at) {
            this.text = text;
            this.at = new Vector3(at);
        }
    }

    private final InputAdapter input = new InputAdapter() {
        @Override
        public boolean touchDown(int x, int y, int pointer, int button) {
            float sy = Gdx.graphics.getHeight() - y;
            if (backBtn.contains(x, sy)) {
                game.showLobby();
                return true;
            }
            if (inCircle(x, sy, fireBtn)) {
                firePointer = pointer;
                shoot();
                return true;
            }
            if (inCircle(x, sy, jumpBtn)) {
                jumpRequested = true;
                return true;
            }
            if (reloadBtn.contains(x, sy)) {
                weapon.startReload();
                return true;
            }
            if (sprintBtn.contains(x, sy) && sprintPointer == NO_POINTER) {
                sprintPointer = pointer;
                return true;
            }
            if (x < Gdx.graphics.getWidth() * 0.5f && joyPointer == NO_POINTER) {
                joyPointer = pointer;
                joyCenter.set(x, sy);
                return true;
            }
            if (x >= Gdx.graphics.getWidth() * 0.5f) {
                look.start(pointer, x, sy);     // ignorado se outro dedo já estiver arrastando a câmera
            }
            return true;
        }

        @Override
        public boolean touchDragged(int x, int y, int pointer) {
            float sy = Gdx.graphics.getHeight() - y;
            if (pointer == joyPointer) {
                joyKnob.set(x, sy);
                joystick.setOffset(x - joyCenter.x, sy - joyCenter.y);
            } else if (look.drag(pointer, x, sy, LOOK_SENS)) {
                rig.rotate(look.yawDeltaDeg(), look.pitchDeltaDeg());
                look.consumeDeltas();
            }
            return true;
        }

        @Override
        public boolean touchUp(int x, int y, int pointer, int button) {
            if (pointer == joyPointer) {
                joyPointer = NO_POINTER;
                joystick.reset();
            }
            look.end(pointer);
            if (pointer == sprintPointer) sprintPointer = NO_POINTER;
            if (pointer == firePointer) firePointer = NO_POINTER;
            return true;
        }
    };

    public CharacterTrainingScreen(Navigator game) {
        this.game = game;
        CharacterAssets assets = CharacterAssets.get();          // carrega uma vez, reutilizado
        sm = new SceneManager(80);
        sm.camera = cam;
        env = sm.environment;
        env.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.45f, 0.45f, 0.5f, 1f));
        env.add(new DirectionalLight().set(0.9f, 0.88f, 0.8f, -0.4f, -1f, -0.35f));

        buildRoom();
        player = new CharacterRig(assets);
        botRig = new CharacterRig(assets);
        // as duas instâncias seguram o fuzil (é o mesmo modelo, com a arma presa à mão direita)
        player.setHold(HoldPose.rifleLowReady());
        botRig.setHold(HoldPose.rifleLowReady());
        sm.addScene(player.scene);
        sm.addScene(botRig.scene);
        botRig.setPlacement(0f, BOT_Z_M, 180f);
        botRig.setRest();
        botRig.update(0f, true);

        cam.near = 0.1f;
        cam.far = 200f;
        rig.rotate(0f, 0f);
    }

    /** Piso, paredes, coberturas e marcas. Mesmo layout da sala de cápsula, com as mesmas colisões. */
    private void buildRoom() {
        ModelBuilder mb = new ModelBuilder();
        long attrs = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal;
        Model floor = mb.createBox(60f, 0.1f, 60f, new Material(ColorAttribute.createDiffuse(0.30f, 0.33f, 0.28f, 1f)), attrs);
        Model wall = mb.createBox(60f, 3f, 0.5f, new Material(ColorAttribute.createDiffuse(0.42f, 0.42f, 0.40f, 1f)), attrs);
        Model cover = mb.createBox(2.4f, 1.2f, 0.7f, new Material(ColorAttribute.createDiffuse(0.36f, 0.27f, 0.18f, 1f)), attrs);
        Model mark = mb.createBox(0.4f, 0.03f, 1.6f, new Material(ColorAttribute.createDiffuse(0.9f, 0.75f, 0.1f, 1f)), attrs);
        roomModels.add(floor);
        roomModels.add(wall);
        roomModels.add(cover);
        roomModels.add(mark);
        sm.addScene(new Scene(new ModelInstance(floor, 0f, -0.05f, 0f)));
        sm.addScene(new Scene(new ModelInstance(wall, 0f, 1.5f, -30f)));
        sm.addScene(new Scene(new ModelInstance(wall, 0f, 1.5f, 30f)));
        ModelInstance west = new ModelInstance(wall, -30f, 1.5f, 0f);
        west.transform.rotate(Vector3.Y, 90f);
        sm.addScene(new Scene(west));
        ModelInstance east = new ModelInstance(wall, 30f, 1.5f, 0f);
        east.transform.rotate(Vector3.Y, 90f);
        sm.addScene(new Scene(east));
        for (float d = 10f; d <= 50f; d += 10f) {
            sm.addScene(new Scene(new ModelInstance(mark, -2f, 0.02f, d)));
            sm.addScene(new Scene(new ModelInstance(mark, 2f, 0.02f, d)));
        }
        sm.addScene(new Scene(new ModelInstance(cover, -6f, 0.6f, 8f)));
        sm.addScene(new Scene(new ModelInstance(cover, 6f, 0.6f, 12f)));
        sm.addScene(new Scene(new ModelInstance(cover, -4f, 0.6f, 34f)));
        colliders.addBox(0f, 1.5f, -30f, 60f, 3f, 0.5f);
        colliders.addBox(0f, 1.5f, 30f, 60f, 3f, 0.5f);
        colliders.addBox(-30f, 1.5f, 0f, 0.5f, 3f, 60f);
        colliders.addBox(30f, 1.5f, 0f, 0.5f, 3f, 60f);
        colliders.addBox(-6f, 0.6f, 8f, 2.4f, 1.2f, 0.7f);
        colliders.addBox(6f, 0.6f, 12f, 2.4f, 1.2f, 0.7f);
        colliders.addBox(-4f, 0.6f, 34f, 2.4f, 1.2f, 0.7f);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input);
    }

    @Override
    public void resize(int width, int height) {
        cam.viewportWidth = width;
        cam.viewportHeight = height;
        cam.update();
        hud.setToOrtho(false, width, height);
        fireBtn.set(width - 180f, 40f, 130f, 130f);
        jumpBtn.set(width - 330f, 40f, 120f, 120f);
        reloadBtn.set(width - 180f, 200f, 130f, 60f);
        sprintBtn.set(width - 330f, 200f, 120f, 60f);
        backBtn.set(20f, height - 72f, 170f, 52f);
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 0.05f);
        frames++;
        elapsed += dt;
        weapon.update(dt);
        moveAndAnimate(dt);
        updateCamera(dt);

        botRig.setPlacement(0f, BOT_Z_M, 180f);
        botRig.update(dt, true);
        botRig.bonePositions(bones);
        SkeletonLayout.build(bones, segments, botCapsules);

        for (int i = popups.size - 1; i >= 0; i--) {
            popups.get(i).timeS -= dt;
            if (popups.get(i).timeS <= 0f) popups.removeIndex(i);
        }

        Gdx.gl.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        Gdx.gl.glClearColor(0.42f, 0.58f, 0.74f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        sm.update(dt);
        sm.render();
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        drawHud();
    }

    /** Botão CORRER pressionado (ou teste de fumaça). A corrida depende deste estado, não da velocidade do analógico. */
    private boolean sprintHeld() {
        return smokeSprint || sprintPointer != NO_POINTER;
    }

    /**
     * Analógico → velocidade no mundo (relativa à câmera) → colisão → estado de locomoção → clipe.
     * O corpo gira para a câmera só com o botão CORRER ({@link BodyFacing}). A locomoção (andar, strafe) é lida em
     * relação ao corpo, então o clipe sempre corresponde ao movimento que aparece na tela.
     */
    private void moveAndAnimate(float dt) {
        rig.forwardFlat(camFwd);
        rig.rightFlat(camRight);
        float jx = smokeActive ? smokeX : joystick.x();
        float jy = smokeActive ? smokeY : joystick.y();
        float mag = (float) Math.sqrt(jx * jx + jy * jy);
        boolean sprint = sprintHeld();
        // strafe (lateral) anda na velocidade de caminhada: o clipe strafe foi feito nessa velocidade
        boolean lateralIntent = Math.abs(jx) > Math.abs(jy) * 1.5f;
        boolean running = sprint && !lateralIntent;
        float speed = (running ? RUN_MS : WALK_MS) * Math.min(1f, mag);
        vel.set(camRight).scl(jx * speed).mulAdd(camFwd, jy * speed);
        before.set(playerPos);
        if (mag > 0.01f) {
            mover.move(playerPos, vel.x * dt, vel.z * dt, colliders);
        }
        playerPos.x = MathUtils.clamp(playerPos.x, -ARENA_HALF_M, ARENA_HALF_M);
        playerPos.z = MathUtils.clamp(playerPos.z, -ARENA_HALF_M, ARENA_HALF_M);
        float dx = (playerPos.x - before.x) / Math.max(dt, 1e-4f);
        float dz = (playerPos.z - before.z) / Math.max(dt, 1e-4f);

        body.update(dt, rig.yawDeg(), sprint);
        body.forwardFlat(bodyFwd);
        body.rightFlat(bodyRight);
        float forwardMs = dx * bodyFwd.x + dz * bodyFwd.z;
        float lateralMs = dx * bodyRight.x + dz * bodyRight.z;

        boolean jump = jumpRequested;
        jumpRequested = false;
        loco.update(dt, forwardMs, lateralMs, running, true, jump);
        if (loco.state() != lastState) {
            lastState = loco.state();
        }
        String clip = loco.clipName();
        if (clip == null) {
            player.setRest();
        } else {
            player.playClip(clip, loco.playbackSpeed(), 0.2f);
        }
        player.setPlacement(playerPos.x, playerPos.z, body.yawDeg());
        player.update(dt, loco.state() != LocomotionMachine.State.JUMP);
        if (loco.state() == LocomotionMachine.State.JUMP) {
            float footWorld = player.lowestFootY() + player.rootYValue();
            jumpMaxFootM = Math.max(jumpMaxFootM, footWorld);
        } else if (jumpMaxFootM > -1f) {
            lastJumpMaxFootM = jumpMaxFootM;
            jumpMaxFootM = -1f;
        }
    }

    private void updateCamera(float dt) {
        pivot.set(playerPos).add(0f, EYE_M, 0f);
        rig.forward(fwd);
        float dist = cameraCollision.resolve(dt, pivot, fwd, rig.distanceM(), colliders);
        rig.cameraPosition(pivot, dist, camPos);
        cam.position.set(camPos);
        cam.direction.set(fwd);
        cam.up.set(0f, 1f, 0f);
        cam.update();
    }

    /** Tiro do botão FOGO: raio do centro da câmera contra as cápsulas do bot e contra as paredes. */
    private void shoot() {
        if (!weapon.tryFire()) return;
        ray.set(camPos, fwd);
        ShotResolver.Result r = ShotResolver.resolveCapsules(ray, RANGE_M, colliders, botCapsules);
        if (r.kind == ShotResolver.Kind.BODY) {
            float damage = bot.hit(weapon.spec().damage, r.region);
            popups.add(new Popup(r.region.label + " -" + (int) damage, r.point));
            lastInfo = "ULTIMO: " + r.region.label + " -" + (int) damage;
        } else if (r.kind == ShotResolver.Kind.WORLD) {
            lastInfo = "PAREDE";
        } else {
            lastInfo = "ERROU";
        }
    }

    /** Teste de fumaça: entrada do analógico simulada (x = direita, y = frente), em -1..1. */
    public void smokeJoystick(float x, float y) {
        smokeActive = true;
        smokeX = x;
        smokeY = y;
    }

    /**
     * Teste de fumaça: aponta a câmera para o tronco do bot. A câmera orbita o pivô, então a origem do raio muda
     * com o yaw: a mira é refeita algumas vezes, cada uma com a posição da câmera já girada.
     */
    public void smokeAimAtBot() {
        Vector3 torso = botRig.node("Spine1") == null ? null
                : botRig.node("Spine1").globalTransform.getTranslation(new Vector3()).mul(botRig.inst.transform);
        if (torso == null) return;
        for (int i = 0; i < 4; i++) {
            updateCamera(0f);
            float dx = torso.x - camPos.x, dz = torso.z - camPos.z;
            float targetYaw = MathUtils.atan2(dx, dz) * MathUtils.radiansToDegrees;
            float dist = (float) Math.sqrt(dx * dx + dz * dz);
            float targetPitch = MathUtils.atan2(camPos.y - torso.y, dist) * MathUtils.radiansToDegrees;
            rig.rotate(BodyFacing.shortestDeltaDeg(rig.yawDeg(), targetYaw), targetPitch - rig.pitchDeg());
        }
        updateCamera(0f);
    }

    /**
     * Teste de fumaça: um arrasto da câmera de (0,0) até (dxPx, dyPx), pelo mesmo {@link LookDrag} do toque.
     * Y para cima, como no toque.
     */
    public void smokeDrag(float dxPx, float dyPx) {
        if (!look.start(SMOKE_POINTER, 0f, 0f)) return;   // um dedo real já está arrastando a câmera
        look.drag(SMOKE_POINTER, dxPx, dyPx, LOOK_SENS);
        rig.rotate(look.yawDeltaDeg(), look.pitchDeltaDeg());
        look.end(SMOKE_POINTER);
    }

    /** Teste de fumaça: posiciona o jogador e gira a câmera até um yaw (sem passar pela animação). */
    public void smokePlace(float x, float z, float yawDeg) {
        playerPos.set(x, 0f, z);
        rig.rotate(BodyFacing.shortestDeltaDeg(rig.yawDeg(), yawDeg), 0f);
        updateCamera(0f);
    }

    /** Teste de fumaça: volta a usar o analógico e os botões reais (desliga a entrada simulada). */
    public void smokeRealInput() {
        smokeActive = false;
        smokeSprint = false;
    }

    /** Teste de fumaça: eventos de toque com ponteiro explícito, pelos mesmos handlers do jogo (coordenadas de tela). */
    public void smokeTouchDown(int pointer, int x, int y) { input.touchDown(x, y, pointer, 0); }

    public void smokeTouchDragged(int pointer, int x, int y) { input.touchDragged(x, y, pointer); }

    public void smokeTouchUp(int pointer, int x, int y) { input.touchUp(x, y, pointer, 0); }

    /** Teste de fumaça: botão CORRER pressionado ou solto. */
    public void smokeSprint(boolean on) {
        smokeSprint = on;
    }

    /** Teste de fumaça: pulo pedido (mesmo caminho do botão PULAR). */
    public void smokeJump() {
        jumpRequested = true;
    }

    /** Estado para logs e testes (sem GL). */
    public String status() {
        Vector3 hips = botRig.node("Hips") == null ? null
                : botRig.node("Hips").globalTransform.getTranslation(new Vector3()).mul(botRig.inst.transform);
        return "estado=" + loco.state() + " clipe=" + loco.clipName() + " modo=" + player.mode()
                + " jogador=(" + f(playerPos.x) + "," + f(playerPos.z) + ") pés_mundo_y=" + f(player.lowestFootY() + player.rootYValue())
                + " | corpo_yaw=" + f(body.yawDeg()) + " camera_yaw=" + f(rig.yawDeg()) + " camera_pitch=" + f(rig.pitchDeg())
                + " camera_dist=" + f(cameraCollision.currentM()) + " correr=" + sprintHeld()
                + " joystick=(" + f(joystick.x()) + "," + f(joystick.y()) + ")"
                + " mao_dir_erro_m=" + String.format(java.util.Locale.ROOT, "%.4f", player.holdReport().rightErrM) + " mao_esq_erro_m=" + String.format(java.util.Locale.ROOT, "%.4f", player.holdReport().leftErrM)
                + " | bot: acertos=" + bot.hits() + " dano=" + (int) bot.totalDamage()
                + " cabeças=" + bot.headshots() + " último=" + bot.lastRegion()
                + " quadril=" + (hips == null ? "-" : "(" + f(hips.x) + "," + f(hips.y) + "," + f(hips.z) + ")")
                + " cápsulas=" + botCapsules.size()
                + " pulo_altura_max_pés=" + f(lastJumpMaxFootM);
    }

    /** Um tiro automático (teste de fumaça do desktop). Devolve o status após o tiro. */
    public String smokeShot() {
        shoot();
        return status() + " | " + lastInfo;
    }

    /** Captura do quadro atual para arquivo PNG (teste de fumaça). */
    public void capture(String path) {
        int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
        com.badlogic.gdx.graphics.Pixmap pm = ScreenUtils.getFrameBufferPixmap(0, 0, w, h);
        com.badlogic.gdx.graphics.Pixmap up = new com.badlogic.gdx.graphics.Pixmap(w, h, pm.getFormat());
        for (int y = 0; y < h; y++) up.drawPixmap(pm, 0, y, 0, h - 1 - y, w, 1);
        com.badlogic.gdx.graphics.PixmapIO.writePNG(Gdx.files.absolute(path), up);
        up.dispose();
        pm.dispose();
    }

    private static String f(float v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    private void drawHud() {
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        hud.update();
        shapes.setProjectionMatrix(hud.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.5f);
        shapes.rect(backBtn.x, backBtn.y, backBtn.width, backBtn.height);
        shapes.rect(reloadBtn.x, reloadBtn.y, reloadBtn.width, reloadBtn.height);
        if (sprintHeld()) shapes.setColor(0.9f, 0.65f, 0.1f, 0.75f);
        shapes.rect(sprintBtn.x, sprintBtn.y, sprintBtn.width, sprintBtn.height);
        shapes.setColor(0f, 0f, 0f, 0.5f);
        shapes.setColor(0.8f, 0.2f, 0.15f, 0.7f);
        shapes.ellipse(fireBtn.x, fireBtn.y, fireBtn.width, fireBtn.height, 48);
        shapes.setColor(0.2f, 0.5f, 0.8f, 0.7f);
        shapes.ellipse(jumpBtn.x, jumpBtn.y, jumpBtn.width, jumpBtn.height, 48);
        if (joyPointer != -1) {
            shapes.setColor(1f, 1f, 1f, 0.25f);
            shapes.ellipse(joyCenter.x - 110f, joyCenter.y - 110f, 220f, 220f, 48);
            shapes.setColor(1f, 1f, 1f, 0.6f);
            shapes.ellipse(joyKnob.x - 30f, joyKnob.y - 30f, 60f, 60f, 24);
        }
        shapes.setColor(1f, 1f, 1f, 0.9f);
        shapes.rect(w / 2f - 12f, h / 2f - 1f, 24f, 2f);
        shapes.rect(w / 2f - 1f, h / 2f - 12f, 2f, 24f);
        shapes.end();

        batch.setProjectionMatrix(hud.combined);
        batch.begin();
        font.getData().setScale(1.4f);
        font.setColor(Color.WHITE);
        drawCentered("VOLTAR", backBtn);
        drawCentered("RECARREGAR", reloadBtn);
        drawCentered("CORRER", sprintBtn);
        drawCentered("FOGO", fireBtn);
        drawCentered("PULAR", jumpBtn);
        font.getData().setScale(1.4f);
        font.draw(batch, "PENTE " + weapon.magazine() + " / RESERVA " + weapon.reserve()
                + (weapon.isReloading() ? "  RECARREGANDO" : ""), 20f, h - 100f);
        font.draw(batch, "PERSONAGEM: " + loco.state() + "  (clipe: " + (loco.clipName() == null ? "repouso" : loco.clipName()) + ")", 20f, h - 130f);
        font.draw(batch, "BOT: VIDA INFINITA  ACERTOS " + bot.hits() + "  DANO " + (int) bot.totalDamage()
                + "  CABECAS " + bot.headshots(), 20f, h - 160f);
        font.draw(batch, lastInfo, 20f, h - 190f);
        font.getData().setScale(1.8f);
        for (int i = 0; i < popups.size; i++) {
            Popup p = popups.get(i);
            projected.set(p.at);
            cam.project(projected);
            font.setColor(1f, 0.9f, 0.2f, Math.min(1f, p.timeS / POPUP_S * 2f));
            font.draw(batch, p.text, projected.x, h - projected.y);
        }
        batch.end();
    }

    private void drawCentered(String text, Rectangle r) {
        glyph.setText(font, text);
        font.draw(batch, text, r.x + (r.width - glyph.width) / 2f, r.y + (r.height + glyph.height) / 2f);
    }

    private static boolean inCircle(float x, float y, Rectangle r) {
        float cx = r.x + r.width / 2f, cy = r.y + r.height / 2f;
        float dx = x - cx, dy = y - cy;
        return dx * dx + dy * dy <= (r.width / 2f) * (r.width / 2f);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        sm.dispose();
        player.dispose();
        botRig.dispose();
        shapes.dispose();
        batch.dispose();
        font.dispose();
        for (Model m : roomModels) m.dispose();
    }
}
