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
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.semlimites.anim.LocomotionMachine;
import com.semlimites.camera.AimZoom;
import com.semlimites.anim.GroundMovement;
import com.semlimites.camera.BodyFacing;
import com.semlimites.camera.CameraAimProfile;
import com.semlimites.camera.ShoulderCameraRig;
import com.semlimites.character.CharacterAssets;
import com.semlimites.character.CharacterRig;
import com.semlimites.combat.BodyRegion;
import com.semlimites.combat.Capsule;
import com.semlimites.combat.ActionRules;
import com.semlimites.combat.Grenade;
import com.semlimites.combat.ShotResolver;
import com.semlimites.combat.SkeletonLayout;
import com.semlimites.fx.ShotEffects;
import com.semlimites.hud.Reticles;
import com.semlimites.input.AimController;
import com.semlimites.input.Sensitivity;
import com.semlimites.settings.AimSettingsStore;
import com.semlimites.settings.GameSettings;
import com.semlimites.settings.HudCustomStore;
import com.semlimites.weapons.WeaponCatalog;
import com.semlimites.mira.AimCoordinator;
import com.semlimites.weapons.Sight;
import com.semlimites.camera.AimZoom;
import com.semlimites.weapons.RecoilState;
import com.badlogic.gdx.math.collision.Ray;
import com.semlimites.hud.ButtonId;
import com.semlimites.hud.HudInput;
import com.semlimites.hud.HudLayout;
import com.semlimites.hud.MobileHud;
import com.semlimites.loot.LootBox;
import com.semlimites.player.Inventory;
import com.semlimites.player.PlayerVitals;
import com.semlimites.player.Posture;
import com.semlimites.training.TrainingBot;
import com.semlimites.weapons.HoldPose;
import com.semlimites.weapons.WeaponSpec;
import com.semlimites.weapons.WeaponState;
import com.semlimites.world.CircleMover;
import com.semlimites.world.Colliders;
import com.semlimites.world.MedievalWall;
import com.semlimites.fx.MedievalWallArt;
import net.mgsx.gltf.scene3d.scene.Scene;
import net.mgsx.gltf.scene3d.scene.SceneManager;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Sala de treinamento com o personagem humanoide real (módulo :character, gdx-gltf) e o HUD mobile de 16 controles.
 *
 * Controles: analógico (movimento relativo à câmera), correr (segurar), atirar (segurar: automático pela cadência),
 * mirar (segurar: câmera mais fechada), pular, agachar e deitar (alternam), recarregar, granada (segurar para carregar,
 * soltar para arremessar), kit médico (cura em 4 s), parede de proteção, mochila (painel com o inventário), coleta de
 * caixa e de munição. Troca rápida e coleta de arma aparecem desativadas: não há segunda arma no projeto.
 *
 * Os toques passam por {@link HudInput} (um papel por dedo). A câmera é arrastada na metade direita, fora dos
 * controles. O bot é invencível, como antes. A versão com cápsula continua disponível (fallback).
 */
public class CharacterTrainingScreen extends ScreenAdapter {
    static final float WALK_MS = 1.6f;
    static final float RUN_MS = 4.2f;
    static final float ARENA_HALF_M = 28f;
    static final float BOT_Z_M = 20f;
    static final float LOOK_SENS = 0.18f;
    static final float POPUP_S = 1.2f;
    static final float RANGE_M = 150f;
    static final float FLASH_S = 0.15f;
    static final float BLAST_S = 0.35f;
    static final float CHEST_M = 1.2f;
    /** Ponteiro do teste de fumaça para arrastar a câmera (não é um dedo real). */
    private static final int SMOKE_POINTER = 4242;
    /** Caixas de loot: posição e conteúdo (munição, kits, granadas, paredes). */
    private static final float[][] LOOT_SPOTS = {{-12f, -10f}, {12f, -6f}, {-14f, 18f}};
    private static final int[][] LOOT_CONTENTS = {{60, 2, 1, 0}, {30, 1, 2, 1}, {90, 0, 0, 1}};

    private final Navigator game;
    private final PerspectiveCamera cam = new PerspectiveCamera(AimZoom.FOV_NORMAL_DEG, 1280f, 720f);
    private final OrthographicCamera hudCam = new OrthographicCamera();
    private final SceneManager sm;
    private final Environment env;
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout glyph = new GlyphLayout();

    private final List<Model> roomModels = new ArrayList<>();
    private final Colliders colliders = new Colliders();
    private final CircleMover mover = new CircleMover(0.35f);
    /** Câmera de ombro do pacote (SEM LIMITES Camera): pivô, colisão, perfis de mira e FOV. */
    private final ShoulderCameraRig rig;
    private int recoilSide = 1;   // deriva lateral do recuo alterna de lado a cada tiro
    /** Movimento no chão com giro (ver GroundMovement): o corpo gira para a direção do movimento e só anda para frente. */
    private final GroundMovement ground = new GroundMovement(0f);
    private final Posture posture = new Posture();
    private final PlayerVitals vitals = new PlayerVitals();
    private final Inventory inv = new Inventory();
    private final WeaponState weapon = new WeaponState(WeaponSpec.trainingRifle());
    private final TrainingBot bot = new TrainingBot();
    private final LocomotionMachine loco = new LocomotionMachine();
    /** Muralhas implantadas pelo botão de parede (até MAX_MURALHAS), cada uma com seu visual. */
    private final List<MedievalWall> muralhas = new ArrayList<>();
    private final List<MedievalWallArt> muralhaArts = new ArrayList<>();
    private static final int MAX_MURALHAS = 4;
    private static final float RAIO_JOGADOR_M = 0.45f;
    private final List<LootBox> loot = new ArrayList<>();
    private final Map<LootBox, Scene> lootScenes = new HashMap<>();
    private final List<Thrown> thrown = new ArrayList<>();
    private final List<Blast> blasts = new ArrayList<>();
    private Model lootModel, grenadeModel, blastModel;

    private final CharacterRig player;
    private final CharacterRig botRig;
    private boolean wasProne, pendingSnap;
    private final List<Capsule> botCapsules = new ArrayList<>();
    private final List<SkeletonLayout.Segment> segments = SkeletonLayout.standard();
    private final Map<String, Vector3> bones = new HashMap<>();

    /** Posição inicial do jogador: ao lado da linha de tiro, para não esconder o bot atrás de si. */
    private final Vector3 playerPos = new Vector3(-2f, 0f, -4f);
    private final Vector3 before = new Vector3();
    private final Vector3 camPos = new Vector3();
    private final Vector3 shoulderOrigin = new Vector3();
    private final Vector3 fwd = new Vector3();
    private final Vector3 camRight = new Vector3();
    private final Vector3 camFwd = new Vector3();
    private final Vector3 bodyFwd = new Vector3();
    private final Vector3 vel = new Vector3();
    private final Vector3 tmp = new Vector3();
    private final Vector3 projected = new Vector3();
    private final Ray ray = new Ray();

    private HudLayout layout = HudLayout.of(1280f, 720f, HudCustomStore.load());
    private final HudInput input = new HudInput(layout);
    private final MobileHud mobileHud = new MobileHud();
    private final float[] flashS = new float[ButtonId.values().length];
    private final Set<ButtonId> smokeHolds = EnumSet.noneOf(ButtonId.class);
    private final Set<ButtonId> smokeTaps = EnumSet.noneOf(ButtonId.class);
    /** Travas dos botões de um toque: MIRAR e CORRER ligam no primeiro toque e desligam no segundo. */
    private boolean aimLatched, runLatched;
    private boolean jumpRequested;
    private float grenadeChargeS;
    private boolean grenadeWasHeld;
    private LootBox nearLoot;
    private final RecoilState recoil = new RecoilState();
    private final Vector3 botTorsoFallback = new Vector3(0f, 1.2f, BOT_Z_M);
    private final AimCoordinator coordinator = new AimCoordinator();
    private final Sensitivity sensitivity = GameSettings.get().sensitivity();   // a mesma das configurações: vale na hora
    private final AimController aimCtrl = new AimController();
    /** Arma em uso: rifle de treino, categoria FUZIL (ver WeaponCatalog). */
    private static final WeaponCatalog.Category WEAPON_CAT = WeaponCatalog.Category.FUZIL;
    private Sight sight = Sight.NONE;
    private AimCoordinator.Mode aimMode = AimCoordinator.Mode.PADRAO;
    private boolean firedLastFrame;
    private final Vector3 muzzleTmp = new Vector3();
    private ShotEffects fx;
    /** Blend da postura de combate (0 = pega baixa, 1 = coronha no ombro). */
    private float aimBlendS;
    static final float AIM_POSE_RATE = 6f;

    /** Entrada simulada (teste de fumaça): substitui o analógico real enquanto ativa. */
    private boolean smokeActive;
    private float smokeX, smokeY;

    private final Array<Popup> popups = new Array<>();
    private String lastInfo = "";
    private int frames;
    private float elapsed;
    private LocomotionMachine.State lastState;
    private float jumpMaxFootM = -1f;
    private float runBlendS, legBackS, crouchS;
    private float lastJumpMaxFootM = 0f;

    private static final class Popup {
        final String text;
        final Vector3 at;
        final boolean head;
        float timeS = POPUP_S;
        Popup(String text, Vector3 at, boolean head) {
            this.text = text;
            this.at = new Vector3(at);
            this.head = head;
        }
    }

    /** Granada em voo: a física fica na {@link Grenade}; aqui só o desenho. */
    private static final class Thrown {
        final Grenade g;
        final Scene scene;
        Thrown(Grenade g, Scene scene) {
            this.g = g;
            this.scene = scene;
        }
    }

    /** Clarão da explosão, só para ver onde a granada caiu. O dano é calculado à parte. */
    private static final class Blast {
        final Scene scene;
        float left = BLAST_S;
        Blast(Scene scene) {
            this.scene = scene;
        }
    }

    private final InputAdapter inputAdapter = new InputAdapter() {
        @Override
        public boolean touchDown(int x, int y, int pointer, int button) {
            input.down(pointer, x, Gdx.graphics.getHeight() - y);
            return true;
        }

        @Override
        public boolean touchDragged(int x, int y, int pointer) {
            input.dragged(pointer, x, Gdx.graphics.getHeight() - y);
            return true;
        }

        @Override
        public boolean touchUp(int x, int y, int pointer, int button) {
            input.up(pointer);
            return true;
        }
    };

    public CharacterTrainingScreen(Navigator game) {
        this.game = game;
        this.rig = new ShoulderCameraRig(cam, colliders);
        weapon.setInfinite(true);                 // treino: munição infinita
        CharacterAssets assets = CharacterAssets.get();          // carrega uma vez, reutilizado
        sm = new SceneManager(80);
        sm.camera = cam;
        fx = new ShotEffects(sm);
        env = sm.environment;
        env.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.45f, 0.45f, 0.5f, 1f));
        env.add(new DirectionalLight().set(0.9f, 0.88f, 0.8f, -0.4f, -1f, -0.35f));
        // luz de preenchimento: a principal aponta para baixo, então as faces verticais (paredes, coberturas, caixas)
        // ficavam sem luz e apareciam pretas. Esta vem da direção oposta à câmera.
        env.add(new DirectionalLight().set(0.32f, 0.33f, 0.36f, 0.3f, -0.25f, 0.9f));

        buildRoom();
        buildLoot();
        player = new CharacterRig(assets);
        botRig = new CharacterRig(assets);
        // as duas instâncias seguram o fuzil (é o mesmo modelo, com a arma presa à mão direita)
        player.setHold(HoldPose.rifleLowReady());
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
        Model floor = mb.createBox(60f, 0.1f, 60f, pbr(0.30f, 0.33f, 0.28f, 1f), attrs);
        Model wallNS = mb.createBox(60f, 6f, 0.5f, pbr(0.36f, 0.38f, 0.40f, 1f), attrs);
        Model wallEW = mb.createBox(0.5f, 6f, 60f, pbr(0.36f, 0.38f, 0.40f, 1f), attrs);
        Model roof = mb.createBox(60f, 0.4f, 60f, pbr(0.20f, 0.21f, 0.23f, 1f), attrs);
        Model column = mb.createBox(0.6f, 6f, 0.6f, pbr(0.25f, 0.27f, 0.30f, 1f), attrs);
        Model cover = mb.createBox(2.4f, 1.2f, 0.7f, pbr(0.36f, 0.27f, 0.18f, 1f), attrs);
        Model mark = mb.createBox(0.4f, 0.03f, 1.6f, pbr(0.9f, 0.75f, 0.1f, 1f), attrs);
        roomModels.add(floor);
        roomModels.add(wallNS);
        roomModels.add(wallEW);
        roomModels.add(roof);
        roomModels.add(column);
        roomModels.add(cover);
        roomModels.add(mark);
        sm.addScene(new Scene(new ModelInstance(floor, 0f, -0.05f, 0f)));
        sm.addScene(new Scene(new ModelInstance(wallNS, 0f, 3f, -30f)));
        sm.addScene(new Scene(new ModelInstance(wallNS, 0f, 3f, 30f)));
        sm.addScene(new Scene(new ModelInstance(wallEW, -30f, 3f, 0f)));
        sm.addScene(new Scene(new ModelInstance(wallEW, 30f, 3f, 0f)));
        sm.addScene(new Scene(new ModelInstance(roof, 0f, 6.2f, 0f)));
        for (float x = -24f; x <= 24f; x += 12f) {          // colunas de aço ao longo das paredes
            for (float z : new float[]{-29.5f, 29.5f}) sm.addScene(new Scene(new ModelInstance(column, x, 3f, z)));
        }
        for (float z = -24f; z <= 24f; z += 12f) {
            for (float x : new float[]{-29.5f, 29.5f}) sm.addScene(new Scene(new ModelInstance(column, x, 3f, z)));
        }
        for (float d = 10f; d <= 50f; d += 10f) {
            sm.addScene(new Scene(new ModelInstance(mark, -2f, 0.02f, d)));
            sm.addScene(new Scene(new ModelInstance(mark, 2f, 0.02f, d)));
        }
        sm.addScene(new Scene(new ModelInstance(cover, -6f, 0.6f, 8f)));
        sm.addScene(new Scene(new ModelInstance(cover, 6f, 0.6f, 12f)));
        sm.addScene(new Scene(new ModelInstance(cover, -4f, 0.6f, 34f)));
        // galpão fechado: paredes de 6 m (o teto é só visual: o movimento usa planta, e uma caixa no teto bloquearia tudo)
        colliders.addBox(0f, 3f, -30f, 60f, 6f, 0.5f);
        colliders.addBox(0f, 3f, 30f, 60f, 6f, 0.5f);
        colliders.addBox(-30f, 3f, 0f, 0.5f, 6f, 60f);
        colliders.addBox(30f, 3f, 0f, 0.5f, 6f, 60f);
        colliders.addBox(-6f, 0.6f, 8f, 2.4f, 1.2f, 0.7f);
        colliders.addBox(6f, 0.6f, 12f, 2.4f, 1.2f, 0.7f);
        colliders.addBox(-4f, 0.6f, 34f, 2.4f, 1.2f, 0.7f);

        ModelBuilder gear = new ModelBuilder();
        grenadeModel = gear.createSphere(0.12f, 0.12f, 0.12f, 12, 12,
                pbr(0.2f, 0.25f, 0.2f, 1f), attrs);
        blastModel = gear.createSphere(1.2f, 1.2f, 1.2f, 16, 16,
                pbr(1f, 0.6f, 0.15f, 1f), attrs);
        roomModels.add(grenadeModel);
        roomModels.add(blastModel);
    }

    /** Caixas de loot: visual e colisão. Cada caixa tem o conteúdo de {@link #LOOT_CONTENTS}. */
    private void buildLoot() {
        lootModel = new ModelBuilder().createBox(0.9f, 0.7f, 0.6f,
                pbr(0.48f, 0.36f, 0.2f, 1f),
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        roomModels.add(lootModel);
        for (int i = 0; i < LOOT_SPOTS.length; i++) {
            float x = LOOT_SPOTS[i][0], z = LOOT_SPOTS[i][1];
            int[] c = LOOT_CONTENTS[i];
            LootBox box = new LootBox(x, z, c[0], c[1], c[2], c[3]);
            loot.add(box);
            Scene s = new Scene(new ModelInstance(lootModel, x, 0.35f, z));
            sm.addScene(s);
            lootScenes.put(box, s);
            colliders.addBox(x, 0.35f, z, 0.9f, 0.7f, 0.6f);
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(inputAdapter);
    }

    @Override
    public void resize(int width, int height) {
        cam.viewportWidth = width;
        cam.viewportHeight = height;
        cam.update();
        hudCam.setToOrtho(false, width, height);
        layout = HudLayout.of(width, height, HudCustomStore.load());
        input.resize(layout);
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 0.05f);
        frames++;
        elapsed += dt;
        weapon.update(dt);
        vitals.update(dt);
        posture.update(dt);
        for (int i = 0; i < muralhas.size(); i++) {
            muralhas.get(i).update(dt);
            muralhaArts.get(i).update(dt);
        }
        for (int i = 0; i < flashS.length; i++) flashS[i] = Math.max(0f, flashS[i] - dt);
        if (input.consumeBack()) {
            game.showLobby();
            return;
        }
        // MIRAR e CORRER: um toque liga, outro desliga (não é preciso segurar)
        if (tap(ButtonId.AIM)) aimLatched = !aimLatched;
        if (tap(ButtonId.RUN)) runLatched = !runLatched;
        // arrasto da câmera deste quadro (acumulado pelos toques desde o quadro anterior)
        // mira: sensibilidade pela categoria em uso; a assistência (AimAssist, sem alterações) corrige a orientação
        boolean aimingNow = aimOn() && !input.isModal();
        rig.setAimProfile(aimingNow ? ShoulderCameraRig.profileFor(sight) : CameraAimProfile.GENERAL);
        boolean firingNow = held(ButtonId.FIRE) && !input.isModal() && !vitals.isHealing();
        boolean pressedNow = firingNow && !firedLastFrame;
        firedLastFrame = firingNow;
        // arrasto em pixels -> graus pelo controlador de mira (suavização; sensibilidade por modo de mira; ao atirar, X/Y)
        float[] px = input.takeLookPixels();
        aimCtrl.addPixels(px[0], px[1]);
        aimCtrl.update(dt, Gdx.graphics.getHeight(), sensitivity, aimingNow, sight.sensitivity, WEAPON_CAT, firingNow);
        float yaw0 = rig.yawDeg(), pitch0 = rig.pitchDeg();
        float[] look = {aimCtrl.yawDeg(), aimCtrl.pitchDeg()};
        // alvo do ímã: o abdômen (osso Spine), não o peito (Spine1)
        Vector3 torso = bones.get("Spine");
        if (torso == null) torso = botTorsoFallback;
        AimCoordinator.Result ar = coordinator.update(dt, aimMode, aimingNow && sight.optic, yaw0, pitch0,
                look[0], look[1], firingNow, pressedNow, torso, true, colliders, shoulderOrigin, RANGE_M, sight.magnification);
        rig.setOrientation(ar.yawDeg, ar.pitchDeg);
        nearLoot = LootBox.nearest(loot, playerPos.x, playerPos.z);
        rig.forwardFlat(camFwd);
        rig.rightFlat(camRight);
        bodyVectors();
        handleTaps();
        // prioridade entre estados: MIRAR e ATIRAR cancelam CORRER. Mirar anda mais devagar; atirar não corre.
        boolean aiming = aimOn() && !input.isModal();
        boolean firing = held(ButtonId.FIRE) && !input.isModal() && !vitals.isHealing();
        boolean canRun = ActionRules.canRun(true, posture.canRun(), aiming, firing, vitals.isHealing(), input.isModal());
        if (!canRun) runLatched = false;          // mirar, atirar, curar ou painel cancelam a corrida
        // postura de combate: sobe com MIRAR ou ATIRAR e desce suavemente ao soltar (sem corte)
        aimBlendS += ((aiming || firing ? 1f : 0f) - aimBlendS) * (1f - (float) Math.exp(-AIM_POSE_RATE * dt));
        if (firing && weapon.tryFire()) {
            fireShot();
        }
        updateGrenadeHold(dt);
        // só atirando o corpo gira para a câmera (o tiro sai da mira). Mirar sozinho não gira o corpo: a tela gira livre.
        moveAndAnimate(dt, runOn(), canRun, firing);
        updateGrenades(dt);
        recoil.update(dt, weapon.spec().recoil);
        fx.update(dt);
        updateCamera(dt);

        botRig.setPlacement(0f, BOT_Z_M, 180f);
        botRig.update(dt, true);
        botRig.bonePositions(bones);
        SkeletonLayout.build(bones, segments, botCapsules);

        for (int i = popups.size - 1; i >= 0; i--) {
            popups.get(i).timeS -= dt;
            if (popups.get(i).timeS <= 0f) popups.removeIndex(i);
        }
        for (int i = blasts.size() - 1; i >= 0; i--) {
            Blast b = blasts.get(i);
            b.left -= dt;
            if (b.left <= 0f) {
                sm.removeScene(b.scene);
                blasts.remove(i);
            }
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

    /** Controle sustentado por toque ou por teste de fumaça. */
    private boolean held(ButtonId id) {
        return input.isHeld(id) || smokeHolds.contains(id);
    }

    /** Toque de um controle TAP (uma vez por pressão), vindo do toque real ou do teste de fumaça. */
    private boolean tap(ButtonId id) {
        boolean real = input.consumeTap(id);
        boolean sim = smokeTaps.remove(id);
        return real || sim;
    }

    private void flash(ButtonId id) {
        flashS[id.ordinal()] = FLASH_S;
    }

    /** Ações dos controles TAP. Cada uma só faz efeito se a ação for válida agora. */
    private void handleTaps() {
        if (input.isModal()) {
            handlePanelTaps();
            return;
        }
        if (tap(ButtonId.BACKPACK)) {
            input.setModal(true);
            flash(ButtonId.BACKPACK);
        }
        boolean airborne = loco.state() == LocomotionMachine.State.JUMP;
        if (tap(ButtonId.CROUCH) && posture.toggleCrouch(airborne)) flash(ButtonId.CROUCH);
        if (tap(ButtonId.PRONE) && posture.toggleProne(airborne)) flash(ButtonId.PRONE);
        if (tap(ButtonId.JUMP) && canJump()) {
            jumpRequested = true;
            flash(ButtonId.JUMP);
        }
        if (tap(ButtonId.RELOAD) && weapon.startReload()) flash(ButtonId.RELOAD);
        if (tap(ButtonId.MEDKIT) && vitals.startHeal(inv, weapon.isReloading())) flash(ButtonId.MEDKIT);
        if (tap(ButtonId.WALL) && deployWall()) flash(ButtonId.WALL);
        if (tap(ButtonId.INTERACT)) {
            MedievalWall perto = muralhaPerto();
            if (perto != null) {
                perto.toggleWindow();
                flash(ButtonId.INTERACT);
            }
        }
        if (tap(ButtonId.PICK_BOX) && nearLoot != null && !nearLoot.isEmpty() && nearLoot.takeAll(inv, weapon) > 0) {
            flash(ButtonId.PICK_BOX);
            afterLoot();
        }
        if (tap(ButtonId.PICK_AMMO) && nearLoot != null && nearLoot.hasAmmo() && nearLoot.takeAmmo(weapon) > 0) {
            flash(ButtonId.PICK_AMMO);
            afterLoot();
        }
        // troca rápida e coleta de arma: sem efeito. O projeto tem um único modelo de arma (ver docs/integracao).
        tap(ButtonId.SWAP);
        tap(ButtonId.PICK_WEAPON);
    }

    /** Pular: no chão, em pé e sem cura em andamento. */
    private boolean canJump() {
        return loco.state() != LocomotionMachine.State.JUMP
                && posture.stance() == Posture.Stance.STAND
                && !vitals.isHealing();
    }

    /** Toques no painel da mochila: USAR KIT (se houver) e FECHAR. */
    private void handlePanelTaps() {
        float u = layout.unit;
        float[] t;
        while ((t = input.pollModalTap()) != null) {
            float[] useKit = MobileHud.panelUseKit(layout.width, layout.height, u);
            float[] close = MobileHud.panelClose(layout.width, layout.height, u);
            if (inRect(useKit, t[0], t[1])) {
                if (vitals.startHeal(inv, weapon.isReloading())) flash(ButtonId.MEDKIT);
            } else if (inRect(close, t[0], t[1])) {
                input.setModal(false);
            }
        }
    }

    /** Material PBR (o shader padrão do gdx-gltf não usa ColorAttribute: sem isso as peças aparecem pretas). */
    private static Material pbr(float r, float g, float b, float a) {
        return new Material(PBRColorAttribute.createBaseColorFactor(new Color(r, g, b, a)),
                PBRFloatAttribute.createMetallic(0f), PBRFloatAttribute.createRoughness(0.9f));
    }

    private static boolean inRect(float[] r, float x, float y) {
        return x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3];
    }

    private void afterLoot() {
        if (nearLoot != null && nearLoot.isEmpty()) {
            Scene s = lootScenes.remove(nearLoot);
            if (s != null) sm.removeScene(s);
        }
    }

    /** Muralha em U na frente do corpo (como o gelo do Free Fire): só com parede no inventário e lugar livre. */
    private boolean deployWall() {
        if (inv.walls() == 0 || muralhas.size() >= MAX_MURALHAS) return false;
        MedievalWall w = MedievalWall.forPlayer(playerPos.x, playerPos.z, bodyFwd.x, bodyFwd.z, GameSettings.get().wallReach());
        if (!w.canPlace(colliders, ARENA_HALF_M, playerPos.x, playerPos.z, RAIO_JOGADOR_M)) return false;
        w.registerColliders(colliders);
        muralhas.add(w);
        muralhaArts.add(new MedievalWallArt(w, sm, env, muralhas.size() == 1));   // luzes só numa muralha
        inv.takeWall();
        lastInfo = "MURALHA IMPLANTADA";
        return true;
    }

    /** A muralha mais próxima ao alcance da janela, ou null. */
    private MedievalWall muralhaPerto() {
        for (MedievalWall w : muralhas) {
            if (w.inInteractRange(playerPos.x, playerPos.z)) return w;
        }
        return null;
    }

    /** Granada: carrega enquanto o botão está pressionado e arremessa ao soltar. */
    private void updateGrenadeHold(float dt) {
        if (held(ButtonId.GRENADE) && !input.isModal()) {
            grenadeChargeS = Math.min(Grenade.CHARGE_S, grenadeChargeS + dt);
            grenadeWasHeld = true;
        } else if (grenadeWasHeld) {
            grenadeWasHeld = false;
            if (inv.takeGrenade()) {
                Vector3 origin = new Vector3(playerPos).add(0f, CHEST_M, 0f).mulAdd(camFwd, 0.3f);
                Grenade g = Grenade.throwFrom(origin, fwd, grenadeChargeS / Grenade.CHARGE_S);
                Scene s = new Scene(new ModelInstance(grenadeModel, origin.x, origin.y, origin.z));
                sm.addScene(s);
                thrown.add(new Thrown(g, s));
                lastInfo = "GRANADA ARREMESSADA";
            }
            grenadeChargeS = 0f;
        }
    }

    /** Física das granadas e explosões: dano ao jogador e ao bot, com linha de visão. */
    private void updateGrenades(float dt) {
        for (int i = thrown.size() - 1; i >= 0; i--) {
            Thrown t = thrown.get(i);
            boolean boom = t.g.update(dt, colliders);
            Vector3 p = t.g.position();
            t.scene.modelInstance.transform.setTranslation(p);
            if (boom) {
                explode(p);
                sm.removeScene(t.scene);
                thrown.remove(i);
            }
        }
    }

    private void explode(Vector3 p) {
        Vector3 chest = new Vector3(playerPos).add(0f, CHEST_M, 0f);
        float dp = Grenade.damageTo(p, chest, colliders);
        if (dp > 0f) vitals.damage(dp);
        Vector3 torso = bones.get("Spine1");
        float db = Grenade.damageTo(p, torso == null ? new Vector3(0f, 1.2f, BOT_Z_M) : torso, colliders);
        bot.explosionDamage(db);
        Scene s = new Scene(new ModelInstance(blastModel, p.x, p.y + 0.2f, p.z));
        sm.addScene(s);
        blasts.add(new Blast(s));
        lastInfo = "EXPLOSAO: jogador -" + f(dp) + "  bot -" + f(db);
        System.out.println("GRANADA explosao em " + f(p.x) + "," + f(p.z) + " dano_jogador=" + f(dp) + " dano_bot=" + f(db));
    }

    /**
     * Analógico → velocidade no mundo (relativa à câmera) → colisão → estado de locomoção → clipe.
     * A locomoção (andar, strafe, marcha à ré) é lida em relação ao corpo, então o clipe corresponde ao movimento
     * visível. Agachado e deitado andam mais devagar ({@link Posture#speedFactor()}).
     */
    private void moveAndAnimate(float dt, boolean runHeld, boolean canRun, boolean aiming) {
        // deitado: o corpo fica no chão e não anda (não há clipe de rastejar; ver docs/integracao/hud-mobile.md)
        boolean prone = posture.stance() == Posture.Stance.PRONE;
        player.setLying(prone);
        if (prone != wasProne) {
            wasProne = prone;
            pendingSnap = true;          // deitar/levantar: sem transição (ver snap abaixo)
        }
        float jx = smokeActive ? smokeX : (input.isModal() || prone ? 0f : input.joyX());
        float jy = smokeActive ? smokeY : (input.isModal() || prone ? 0f : input.joyY());
        ground.update(dt, jx, jy, rig.yawDeg(), runHeld, canRun, posture.speedFactor(), aiming);
        bodyVectors();
        before.set(playerPos);
        float speed = ground.speedMs();
        if (speed > 0f) {
            vel.set(bodyFwd).scl(speed);
            mover.move(playerPos, vel.x * dt, vel.z * dt, colliders);
        }
        playerPos.x = MathUtils.clamp(playerPos.x, -ARENA_HALF_M, ARENA_HALF_M);
        playerPos.z = MathUtils.clamp(playerPos.z, -ARENA_HALF_M, ARENA_HALF_M);
        // a locomoção recebe o deslocamento real (depois da colisão), na direção da frente do corpo
        float dx = (playerPos.x - before.x) / Math.max(dt, 1e-4f);
        float dz = (playerPos.z - before.z) / Math.max(dt, 1e-4f);
        float forwardMs = Math.max(0f, dx * bodyFwd.x + dz * bodyFwd.z);

        boolean jump = jumpRequested;
        jumpRequested = false;
        loco.update(dt, forwardMs, ground.running(), true, jump);
        if (loco.state() != lastState) {
            lastState = loco.state();
        }
        String clip = loco.clipName();
        if (clip == null) {
            player.setRest();
        } else {
            player.playClip(clip, loco.playbackSpeed(), 0.2f);
        }
        player.setPlacement(playerPos.x, playerPos.z, ground.bodyYawDeg());
        rig.forward(tmp);                                   // direção 3D da mira (com a inclinação da câmera)
        player.setAimPose(aimBlendS, tmp);
        // poses do corpo: corrida com a arma, pernas no salto e agachar (transições suaves)
        runBlendS += ((loco.state() == LocomotionMachine.State.RUN ? 1f : 0f) - runBlendS) * (1f - (float) Math.exp(-8f * dt));
        legBackS += ((loco.state() == LocomotionMachine.State.JUMP ? 1f : 0f) - legBackS) * (1f - (float) Math.exp(-14f * dt));
        crouchS += ((posture.stance() == Posture.Stance.CROUCH ? 1f : 0f) - crouchS) * (1f - (float) Math.exp(-8f * dt));
        player.setRunBlend(runBlendS);
        player.setLegPose(legBackS, crouchS);
        player.setRecoil(recoil.pitchDeg(), recoil.backM());
        player.setHop(loco.hopHeightM());                   // salto procedural: sem clipe, os pés continuam no chão + altura
        if (pendingSnap) {
            player.snapPose();
            pendingSnap = false;
        }
        player.update(dt, true);
        if (loco.state() == LocomotionMachine.State.JUMP) {
            float footWorld = player.lowestFootY() + player.rootYValue();
            jumpMaxFootM = Math.max(jumpMaxFootM, footWorld);
        } else if (jumpMaxFootM > -1f) {
            lastJumpMaxFootM = jumpMaxFootM;
            jumpMaxFootM = -1f;
        }
        nearLoot = LootBox.nearest(loot, playerPos.x, playerPos.z);
    }

    private void updateCamera(float dt) {
        // a câmera de ombro (pacote) lê o personagem e o analógico: pivô, colisão, FOV e balanço vêm dela
        boolean modal = input.isModal();
        GameSettings.get().applyTo(rig.tuning());          // câmera: valores das configurações, ao vivo
        rig.update(dt, playerPos, ground.bodyYawDeg(),
                modal ? 0f : input.joyX(), modal ? 0f : input.joyY(), ground.running());
        rig.cameraPosition(camPos);
        fwd.set(cam.direction);
        shoulderOrigin.set(camPos);
        if (inspectOn) {                                       // inspeção de pose (teste): câmera livre, sem efeito no jogo
            cam.position.set(inspectFrom);
            cam.lookAt(inspectTo);
            cam.up.set(0f, 1f, 0f);
            cam.update();
        }
    }

    /** Frente e direita horizontais do corpo (mesma convenção de ThirdPersonRig e BodyFacing). */
    private void bodyVectors() {
        float y = MathUtils.degreesToRadians * ground.bodyYawDeg();
        bodyFwd.set(MathUtils.sin(y), 0f, MathUtils.cos(y));
    }

    /**
     * Um tiro (cadência e munição já validadas por {@link WeaponState#tryFire()}). A mira (centro da câmera) decide o
     * alvo e o dano, pelo sistema de disparo existente. A boca do cano (socket "Muzzle") é a origem visual: se uma
     * parede está entre a boca e o ponto de mira, o tiro para na parede e não atinge o alvo.
     */
    private void fireShot() {
        ray.set(camPos, fwd);
        ShotResolver.Result r = ShotResolver.resolveCapsules(ray, RANGE_M, colliders, botCapsules);
        player.muzzleWorld(muzzleTmp);
        Vector3 end = ShotResolver.muzzleClearance(muzzleTmp, r.point, colliders, new Vector3());
        boolean blocked = ShotResolver.muzzleBlocked(muzzleTmp, r.point, colliders);
        ShotEffects.Impact impact;
        if (blocked) {
            lastInfo = "BLOQUEADO: parede entre a boca e a mira";
            impact = ShotEffects.Impact.WALL;
        } else if (r.kind == ShotResolver.Kind.BODY) {
            float damage = bot.hit(weapon.spec().damage, r.region);
            popups.add(new Popup("-" + (int) damage, r.point, r.region == BodyRegion.HEAD));
            lastInfo = "ULTIMO: -" + (int) damage;     // sem o nome da região: o dano aparece sobre o alvo
            impact = ShotEffects.Impact.BODY;
        } else if (r.kind == ShotResolver.Kind.WORLD) {
            lastInfo = "PAREDE";
            impact = end.y < 0.05f ? ShotEffects.Impact.FLOOR : ShotEffects.Impact.WALL;
        } else {
            lastInfo = "ERROU";
            impact = ShotEffects.Impact.NONE;
        }
        recoil.onShot(weapon.spec().recoil);
        recoilSide = -recoilSide;                       // a deriva lateral alterna de lado
        rig.addRecoil(weapon.spec().recoil.verticalDeg, recoilSide * weapon.spec().recoil.horizontalDeg);
        fx.spawn(muzzleTmp, end, impact);
    }

    /** Teste de fumaça: um tiro, sem o botão. */
    private void shoot() {
        if (weapon.tryFire()) fireShot();
    }

    // --- teste de fumaça (roteiros em DesktopLauncher). Mesmos handlers e coordenadas de tela do toque real. ---

    /** Teste de fumaça: entrada do analógico simulada (x = direita, y = frente), em -1..1. */
    public void smokeJoystick(float x, float y) {
        smokeActive = true;
        smokeX = x;
        smokeY = y;
    }

    /** Teste de fumaça: tipo de mira em uso (retícula, campo de visão e sensibilidade). */
    public void smokeSight(Sight s) {
        sight = s;
    }

    /** Teste de fumaça: comportamento de assistência (PADRÃO, PRECISO AO MIRAR ou CONTROLE TOTAL). */
    public void smokeAimMode(AimCoordinator.Mode m) {
        aimMode = m;
    }

    /** Teste de fumaça: desloca a mira por um erro (graus) para verificar a assistência. */
    public void smokeOffsetAim(float yawDeg, float pitchDeg) {
        rig.rotate(yawDeg, pitchDeg);
    }

    /** Teste de fumaça: volta a usar o analógico e os botões reais (desliga a entrada simulada). */
    public void smokeRealInput() {
        smokeActive = false;
        smokeHolds.clear();
        smokeTaps.clear();
    }

    /** MIRAR está aberta: pela trava do toque ou pelo teste de fumaça. */
    private boolean aimOn() {
        return aimLatched || smokeHolds.contains(ButtonId.AIM);
    }

    /** CORRER está ligada: pela trava do toque ou pelo teste de fumaça. */
    private boolean runOn() {
        return runLatched || smokeHolds.contains(ButtonId.RUN);
    }

    /** Teste de fumaça: botão de segurar (correr, mirar, atirar, granada) pressionado ou solto. */
    public void smokeHold(ButtonId id, boolean on) {
        if (on) smokeHolds.add(id);
        else smokeHolds.remove(id);
    }

    /** Teste de fumaça: correr pressionado ou solto (atalho de {@link #smokeHold}). */
    public void smokeSprint(boolean on) {
        smokeHold(ButtonId.RUN, on);
    }

    /** Teste de fumaça: um acionamento de controle TAP (pular, agachar, recarregar, kit, parede...). */
    public void smokePress(ButtonId id) {
        smokeTaps.add(id);
    }

    /** Teste de fumaça: pulo pedido (mesmo caminho do botão PULAR). */
    public void smokeJump() {
        smokePress(ButtonId.JUMP);
    }

    /** Coordenadas de tela (origem em cima à esquerda, como o toque) do centro de um controle. */
    public float[] smokeSpot(ButtonId id) {
        if (id == ButtonId.JOYSTICK) return new float[]{layout.joyCx, Gdx.graphics.getHeight() - layout.joyCy};
        HudLayout.Spot s = layout.spot(id);
        return new float[]{s.cx, Gdx.graphics.getHeight() - s.cy};
    }

    /** Centro de um botão do painel da mochila (USAR KIT ou FECHAR), em coordenadas de tela. */
    public float[] smokePanelCenter(boolean useKit) {
        float[] r = useKit ? MobileHud.panelUseKit(layout.width, layout.height, layout.unit)
                : MobileHud.panelClose(layout.width, layout.height, layout.unit);
        return new float[]{r[0] + r[2] / 2f, layout.height - (r[1] + r[3] / 2f)};
    }

    /** Teste de fumaça: estado de um controle (para as capturas e para o log). */
    public String smokeLook(ButtonId id) {
        return looks()[id.ordinal()].name();
    }

    /** Toque de teste com ponteiro explícito, pelo mesmo {@link HudInput} do jogo (y em coordenadas de tela). */
    public void smokeTouchDown(int pointer, int x, int y) {
        input.down(pointer, x, Gdx.graphics.getHeight() - y);
    }

    public void smokeTouchDragged(int pointer, int x, int y) {
        input.dragged(pointer, x, Gdx.graphics.getHeight() - y);
    }

    public void smokeTouchUp(int pointer, int x, int y) {
        input.up(pointer);
    }

    /** Teste de fumaça: um arrasto de câmera pelo toque (dx para a direita, dy para cima, em pixels). */
    public void smokeDrag(float dxPx, float dyPx) {
        float cx = 800f, cy = 300f;      // metade direita, fora dos controles, em 1280x720
        input.down(SMOKE_POINTER, cx, cy);
        input.dragged(SMOKE_POINTER, cx + dxPx, cy + dyPx);
        float[] d = input.takeLookDelta(0.18f);          // sensibilidade fixa do teste de fumaça
        rig.rotate(d[0], d[1]);
        input.up(SMOKE_POINTER);
    }

    private boolean inspectOn;
    private final Vector3 inspectFrom = new Vector3(), inspectTo = new Vector3();

    /** Inspeção de pose (teste): posiciona a câmera livremente, olhando para um ponto. Não altera o jogo. */
    public void smokeViewFrom(float fx, float fy, float fz, float tx, float ty, float tz) {
        inspectOn = true;
        inspectFrom.set(fx, fy, fz);
        inspectTo.set(tx, ty, tz);
    }

    public void smokeViewReset() {
        inspectOn = false;
    }

    /** Teste de fumaça: gira só a câmera até um yaw (o jogador fica como está). */
    public void smokeCameraYaw(float yawDeg) {
        rig.rotate(BodyFacing.shortestDeltaDeg(rig.yawDeg(), yawDeg), 0f);
    }

    /**
     * Teste de fumaça: deixa a câmera convergir para a orientação alvo (0,5 s de quadros reais). Com dt zero, a câmera
     * de ombro não se move e a posição usada para mirar fica desatualizada.
     */
    private void settleCamera() {
        for (int i = 0; i < 30; i++) updateCamera(1f / 60f);
    }

    /** Teste de fumaça: posiciona o jogador e gira a câmera até um yaw. */
    public void smokePlace(float x, float z, float yawDeg) {
        playerPos.set(x, 0f, z);
        rig.rotate(BodyFacing.shortestDeltaDeg(rig.yawDeg(), yawDeg), 0f);
        settleCamera();
    }

    /** Teste de fumaça: dá itens ao jogador (kits, granadas, paredes) e munição à reserva. */
    public void smokeGive(int kits, int grenades, int walls, int ammo) {
        inv.addMedkits(kits);
        inv.addGrenades(grenades);
        inv.addWalls(walls);
        weapon.addReserve(ammo);
    }

    /** Teste de fumaça: dano no jogador (interrompe a cura, como o dano real). */
    public void smokeDamage(float amount) {
        vitals.damage(amount);
    }

    /** Teste de fumaça: aponta a câmera para o tronco do bot (a mira é refeita com a câmera já girada). */
    public void smokeAimAtBot() {
        Vector3 torso = botRig.node("Spine1") == null ? null
                : botRig.node("Spine1").globalTransform.getTranslation(new Vector3()).mul(botRig.inst.transform);
        if (torso == null) return;
        for (int i = 0; i < 4; i++) {
            settleCamera();
            float dx = torso.x - camPos.x, dz = torso.z - camPos.z;
            float targetYaw = MathUtils.atan2(dx, dz) * MathUtils.radiansToDegrees;
            float dist = (float) Math.sqrt(dx * dx + dz * dz);
            float targetPitch = MathUtils.atan2(camPos.y - torso.y, dist) * MathUtils.radiansToDegrees;
            rig.rotate(BodyFacing.shortestDeltaDeg(rig.yawDeg(), targetYaw), targetPitch - rig.pitchDeg());
        }
        settleCamera();
    }

    /** Teste de fumaça: um tiro (passa pelo mesmo caminho de cadência e munição). */
    public String smokeShot() {
        shoot();
        return status() + " | " + lastInfo;
    }

    /** Estado para logs e testes (sem GL). */
    public String status() {
        Vector3 hips = botRig.node("Hips") == null ? null
                : botRig.node("Hips").globalTransform.getTranslation(new Vector3()).mul(botRig.inst.transform);
        return "estado=" + loco.state() + " clipe=" + loco.clipName() + " modo=" + player.mode()
                + " jogador=(" + f(playerPos.x) + "," + f(playerPos.z) + ") pés_mundo_y=" + f(player.lowestFootY() + player.rootYValue())
                + " | corpo_yaw=" + f(ground.bodyYawDeg()) + " camera_yaw=" + f(rig.yawDeg()) + " camera_pitch=" + f(rig.pitchDeg())
                + " camera_dist=" + f(rig.armLengthM()) + " fov=" + f(cam.fieldOfView)
                + " correr=" + runOn() + " mirar=" + aimOn()
                + " postura=" + posture.stance() + " joystick=(" + f(input.joyX()) + "," + f(input.joyY()) + ")"
                + " mao_dir_erro_m=" + String.format(Locale.ROOT, "%.4f", player.holdReport().rightErrM)
                + " mao_esq_erro_m=" + String.format(Locale.ROOT, "%.4f", player.holdReport().leftErrM)
                + " | vida=" + f(vitals.hp()) + " curando=" + vitals.isHealing()
                + " kits=" + inv.medkits() + " granadas=" + inv.grenades() + " paredes=" + inv.walls()
                + " muralhas=" + muralhas.size() + " caixas=" + loot.size()
                + " pente=" + weapon.magazine() + " reserva=" + weapon.reserve()
                + " recuo_pitch=" + f(recoil.pitchDeg()) + " recuo_yaw=" + f(recoil.yawDeg()) + " recuo_recuo_m=" + f(recoil.backM())
                + " tiros=" + recoil.shots() + " postura_ombro=" + f(aimBlendS) + " efeitos_vivos=" + fx.liveCount()
                + " caixa_ao_alcance=" + (nearLoot == null ? "nao" : "sim(" + nearLoot.medkits() + "kit,"
                + nearLoot.grenades() + "gr," + nearLoot.walls() + "par," + nearLoot.ammo() + "bal)")
                + " modal=" + input.isModal() + " | bot: acertos=" + bot.hits() + " dano=" + (int) bot.totalDamage()
                + " cabeças=" + bot.headshots() + " último=" + bot.lastRegion()
                + " quadril=" + (hips == null ? "-" : "(" + f(hips.x) + "," + f(hips.y) + "," + f(hips.z) + ")")
                + " cápsulas=" + botCapsules.size()
                + " pulo_altura_max_pés=" + f(lastJumpMaxFootM);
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

    /** Fonte do HUD, escalada pela unidade do layout (acompanha a resolução da tela). */
    private void hudFont(float base) {
        font.getData().setScale(base * layout.unit);
    }

    private static String f(float v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    // --- HUD ---

    /** Estado visual de cada controle neste quadro. */
    private MobileHud.Look[] looks() {
        MobileHud.Look[] l = new MobileHud.Look[ButtonId.values().length];
        java.util.Arrays.fill(l, MobileHud.Look.NORMAL);
        boolean airborne = loco.state() == LocomotionMachine.State.JUMP;
        boolean aiming = aimOn();
        boolean reloading = weapon.isReloading();
        boolean noAmmo = weapon.magazine() == 0 && weapon.reserve() == 0;
        set(l, ButtonId.RUN, !posture.canRun() || vitals.isHealing() ? MobileHud.Look.DISABLED
                : runOn() && !aiming ? MobileHud.Look.PRESSED : MobileHud.Look.NORMAL);
        set(l, ButtonId.AIM, aimOn() ? MobileHud.Look.PRESSED : MobileHud.Look.NORMAL);
        set(l, ButtonId.FIRE, vitals.isHealing() || noAmmo ? MobileHud.Look.DISABLED
                : held(ButtonId.FIRE) ? MobileHud.Look.PRESSED : MobileHud.Look.NORMAL);
        set(l, ButtonId.JUMP, airborne || !posture.canRun() || vitals.isHealing() ? MobileHud.Look.DISABLED
                : flashS[ButtonId.JUMP.ordinal()] > 0f ? MobileHud.Look.PRESSED : MobileHud.Look.NORMAL);
        set(l, ButtonId.CROUCH, airborne ? MobileHud.Look.DISABLED
                : posture.stance() == Posture.Stance.CROUCH ? MobileHud.Look.PRESSED : MobileHud.Look.NORMAL);
        set(l, ButtonId.PRONE, airborne ? MobileHud.Look.DISABLED
                : posture.stance() == Posture.Stance.PRONE ? MobileHud.Look.PRESSED : MobileHud.Look.NORMAL);
        set(l, ButtonId.RELOAD, reloading ? MobileHud.Look.BUSY
                : weapon.magazine() == weapon.spec().magazine || weapon.reserve() == 0 ? MobileHud.Look.DISABLED
                : flashS[ButtonId.RELOAD.ordinal()] > 0f ? MobileHud.Look.PRESSED : MobileHud.Look.NORMAL);
        set(l, ButtonId.SWAP, MobileHud.Look.DISABLED);
        set(l, ButtonId.WALL, inv.walls() == 0 || muralhas.size() >= MAX_MURALHAS
                || !MedievalWall.forPlayer(playerPos.x, playerPos.z, bodyFwd.x, bodyFwd.z, GameSettings.get().wallReach()).canPlace(colliders, ARENA_HALF_M, playerPos.x, playerPos.z, RAIO_JOGADOR_M)
                ? MobileHud.Look.DISABLED : MobileHud.Look.NORMAL);
        MedievalWall perto = muralhaPerto();
        set(l, ButtonId.INTERACT, perto == null ? MobileHud.Look.DISABLED
                : perto.windowOpen() ? MobileHud.Look.PRESSED : MobileHud.Look.NORMAL);
        set(l, ButtonId.GRENADE, inv.grenades() == 0 ? MobileHud.Look.DISABLED
                : held(ButtonId.GRENADE) ? MobileHud.Look.BUSY : MobileHud.Look.NORMAL);
        set(l, ButtonId.MEDKIT, vitals.isHealing() ? MobileHud.Look.BUSY
                : vitals.canHeal(inv, reloading) ? MobileHud.Look.NORMAL : MobileHud.Look.DISABLED);
        set(l, ButtonId.BACKPACK, input.isModal() ? MobileHud.Look.PRESSED : MobileHud.Look.NORMAL);
        set(l, ButtonId.PICK_BOX, nearLoot == null || nearLoot.isEmpty() ? MobileHud.Look.DISABLED : MobileHud.Look.NORMAL);
        set(l, ButtonId.PICK_AMMO, nearLoot == null || !nearLoot.hasAmmo() ? MobileHud.Look.DISABLED : MobileHud.Look.NORMAL);
        set(l, ButtonId.PICK_WEAPON, MobileHud.Look.DISABLED);
        return l;
    }

    private static void set(MobileHud.Look[] l, ButtonId id, MobileHud.Look v) {
        l[id.ordinal()] = v;
    }

    private void drawHud() {
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        hudCam.update();
        batch.setProjectionMatrix(hudCam.combined);
        batch.begin();
        mobileHud.draw(batch, layout, input, looks());
        batch.end();

        batch.setProjectionMatrix(hudCam.combined);
        batch.begin();
        hudFont(1.4f);
        font.setColor(Color.WHITE);
        drawCentered("VOLTAR", layout.back.x, layout.back.y, layout.back.w, layout.back.h);
        hudFont(1.4f);
        font.draw(batch, "PENTE " + weapon.magazine() + " / RESERVA " + weapon.reserve()
                + (weapon.isReloading() ? "  RECARREGANDO" : ""), 20f, h - 100f);
        font.draw(batch, "VIDA " + (int) vitals.hp() + (vitals.isHealing() ? "  CURANDO" : "")
                + "   KITS " + inv.medkits() + "   GRANADAS " + inv.grenades() + "   PAREDES " + inv.walls()
                + "   POSTURA " + postureName(), 20f, h - 130f);
        font.draw(batch, "PERSONAGEM: " + loco.state() + "  (clipe: " + (loco.clipName() == null ? "repouso" : loco.clipName()) + ")", 20f, h - 160f);
        font.draw(batch, "BOT: VIDA INFINITA  ACERTOS " + bot.hits() + "  DANO " + (int) bot.totalDamage()
                + "  CABECAS " + bot.headshots(), 20f, h - 190f);
        font.draw(batch, lastInfo, 20f, h - 220f);
        hudFont(1.8f);
        for (int i = 0; i < popups.size; i++) {
            Popup p = popups.get(i);
            projected.set(p.at);
            cam.project(projected);
            float a = Math.min(1f, p.timeS / POPUP_S * 2f);
            if (p.head) font.setColor(1f, 0.15f, 0.15f, a);    // cabeça: vermelho
            else font.setColor(1f, 0.9f, 0.2f, a);             // corpo: amarelo
            font.draw(batch, p.text, projected.x, h - projected.y);
        }
        batch.end();
        // retícula da mira em uso, no centro da tela (a câmera aponta para o centro)
        if (aimBlendS > 0.02f || sight != Sight.NONE) {
            float alpha = sight == Sight.NONE ? 0.9f : aimBlendS;
            if (alpha > 0.01f) Reticles.draw(shapes, sight, w / 2f, h / 2f, layout.unit, alpha, w, h);
        }
        if (input.isModal()) drawBackpack(w, h);
    }

    private String postureName() {
        switch (posture.stance()) {
            case CROUCH: return "AGACHADO";
            case PRONE: return "DEITADO";
            default: return "EM PE";
        }
    }

    /** Painel da mochila: armas, munição, kits, granadas, paredes, equipamentos e outros itens. */
    private void drawBackpack(int w, int h) {
        float u = layout.unit;
        float[] box = MobileHud.panelBox(w, h, u);
        hudCam.update();
        shapes.setProjectionMatrix(hudCam.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.05f, 0.06f, 0.07f, 0.9f);
        shapes.rect(box[0], box[1], box[2], box[3]);
        float[] useKit = MobileHud.panelUseKit(w, h, u);
        float[] close = MobileHud.panelClose(w, h, u);
        shapes.setColor(inv.medkits() > 0 && vitals.canHeal(inv, weapon.isReloading()) ? new Color(0.2f, 0.5f, 0.3f, 0.9f) : new Color(0.25f, 0.25f, 0.25f, 0.6f));
        shapes.rect(useKit[0], useKit[1], useKit[2], useKit[3]);
        shapes.setColor(0.45f, 0.2f, 0.18f, 0.9f);
        shapes.rect(close[0], close[1], close[2], close[3]);
        shapes.end();
        batch.setProjectionMatrix(hudCam.combined);
        batch.begin();
        hudFont(1.4f);
        font.setColor(Color.WHITE);
        float x = box[0] + 40f * u, y = box[1] + box[3] - 40f * u;
        hudFont(1.2f);
        font.draw(batch, "MOCHILA", x, y);
        font.draw(batch, "Armas: RIFLE DE TREINO  (pente " + weapon.magazine() + ")", x, y - 34f * u);
        font.draw(batch, "Municao: reserva " + weapon.reserve(), x, y - 64f * u);
        font.draw(batch, "Kits medicos: " + inv.medkits() + " de " + Inventory.MEDKIT_MAX, x, y - 94f * u);
        font.draw(batch, "Granadas: " + inv.grenades() + " de " + Inventory.GRENADE_MAX, x, y - 124f * u);
        font.draw(batch, "Paredes: " + inv.walls() + " de " + Inventory.WALL_MAX, x, y - 154f * u);
        font.draw(batch, "Equipamentos e outros itens: nenhum", x, y - 184f * u);
        hudFont(1.4f);
        drawCentered("USAR KIT MEDICO", useKit[0], useKit[1], useKit[2], useKit[3]);
        drawCentered("FECHAR", close[0], close[1], close[2], close[3]);
        batch.end();
    }

    private void drawCentered(String text, float x, float y, float rw, float rh) {
        glyph.setText(font, text);
        font.draw(batch, text, x + (rw - glyph.width) / 2f, y + (rh + glyph.height) / 2f);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        for (MedievalWallArt a : muralhaArts) a.dispose();
        MedievalWallArt.disposeShared();
        sm.dispose();
        player.dispose();
        botRig.dispose();
        shapes.dispose();
        batch.dispose();
        font.dispose();
        mobileHud.dispose();
        if (fx != null) fx.dispose();
        for (Model m : roomModels) m.dispose();
    }
}
