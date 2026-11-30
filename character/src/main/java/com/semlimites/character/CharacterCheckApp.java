package com.semlimites.character;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.AnimationController;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;
import net.mgsx.gltf.scene3d.scene.Scene;
import net.mgsx.gltf.scene3d.scene.SceneManager;

import java.io.File;

/**
 * Executa as verificações do personagem dentro do libGDX (LWJGL3, precisa de contexto OpenGL) e grava capturas
 * das poses em {@code <saida>/*.png}. Sai com código 1 se algum item falhar.
 *
 * Uso: {@code ./gradlew :character:run --args="<pasta de saída>"}
 */
public final class CharacterCheckApp extends ApplicationAdapter {
    private final String root;
    private final String outDir;
    private CharacterChecks checks;
    private SceneManager sm;
    private PerspectiveCamera cam;
    private AnimationController controller;
    private Scene scene;
    private int frame;
    private final String[] poses = {"rest", "walk", "run", "jump"};
    private final String[] clips = {null, "walk", "run", "jump"};
    private final float[] times = {0f, 0.35f, 0.25f, 0.5f};
    private int poseIndex = 0;
    private float poseTime = 0f;
    private final StringBuilder log = new StringBuilder();

    public CharacterCheckApp(String root, String outDir) {
        this.root = root;
        this.outDir = outDir;
    }

    @Override
    public void create() {
        checks = new CharacterChecks();
        try {
            checks.run(root);
        } catch (Throwable t) {
            checks.results.add(new CharacterChecks.Result("execução das verificações sem exceção", false, t.toString()));
            t.printStackTrace(System.out);
        }
        for (CharacterChecks.Result r : checks.results) System.out.println("CHECK " + r);
        System.out.println("CHECK RESUMO: falhas=" + checks.failures() + " de " + checks.results.size());
        if (checks.asset == null) {
            Gdx.app.exit();
            return;
        }
        new File(outDir).mkdirs();
        cam = new PerspectiveCamera(35f, 1000f, 800f);
        cam.near = 0.05f;
        cam.far = 100f;
        sm = new SceneManager(80);
        sm.camera = cam;
        scene = new Scene(checks.asset.scene);
        sm.addScene(scene);
        Environment env = sm.environment;
        env.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.45f, 0.45f, 0.5f, 1f));
        env.add(new DirectionalLight().set(0.9f, 0.88f, 0.8f, -0.4f, -1f, -0.35f));
        controller = new AnimationController(scene.modelInstance);
        if (checks.clipAnimations.size() > 0) {
            scene.modelInstance.copyAnimations(checks.clipAnimations.values());
        }
        cam.position.set(0f, 1.1f, 3.2f);
        cam.lookAt(0f, 1.0f, 0f);
        cam.up.set(0f, 1f, 0f);
        cam.update();
    }

    @Override
    public void render() {
        if (checks == null || checks.asset == null) return;
        float dt = Gdx.graphics.getDeltaTime();
        frame++;
        // espera alguns quadros para o shader e as texturas assentarem antes de capturar
        if (frame < 3) return;
        if (poseIndex < poses.length) {
            String clip = clips[poseIndex];
            if (poseTime == 0f) {
                controller.setAnimation(clip == null ? null : checks.clipAnimations.get(clip).id, -1);
            }
            if (clip != null) {
                controller.update(dt);
            }
            poseTime += dt;
            Gdx.gl.glClearColor(0.12f, 0.13f, 0.15f, 1f);
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
            sm.update(dt);
            sm.render();
            if (poseTime >= times[poseIndex] && frame > 6) {
                capture(poses[poseIndex]);
                poseIndex++;
                poseTime = 0f;
                controller.setAnimation(null, -1);
            }
        } else {
            System.out.println("CHECK CAPTURAS: " + outDir + " (" + poses.length + " poses)");
            Gdx.app.exit();
        }
    }

    private void capture(String name) {
        int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
        Pixmap pm = ScreenUtils.getFrameBufferPixmap(0, 0, w, h);
        Pixmap up = new Pixmap(w, h, pm.getFormat());
        for (int y = 0; y < h; y++) up.drawPixmap(pm, 0, y, 0, h - 1 - y, w, 1);
        PixmapIO.writePNG(Gdx.files.absolute(new File(outDir, name + ".png").getAbsolutePath()), up);
        up.dispose();
        pm.dispose();
    }

    public static void main(String[] args) {
        String root = System.getProperty("semlimites.root", new File(".").getAbsolutePath());
        String out = args.length > 0 ? args[0] : new File(root, "character-captures").getAbsolutePath();
        Lwjgl3ApplicationConfiguration cfg = new Lwjgl3ApplicationConfiguration();
        cfg.setTitle("SEM LIMITES - verificação do personagem");
        cfg.setWindowedMode(1000, 800);
        cfg.useVsync(false);
        cfg.setForegroundFPS(60);
        CharacterCheckApp app = new CharacterCheckApp(root, out);
        new Lwjgl3Application(app, cfg);
        System.exit(app.checks != null && app.checks.failures() == 0 ? 0 : 1);
    }
}
