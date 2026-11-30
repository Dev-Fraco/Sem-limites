package com.semlimites.character;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.g3d.model.Animation;
import com.badlogic.gdx.graphics.g3d.model.NodeAnimation;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.semlimites.ik.TwoBoneIK;
import com.semlimites.weapons.HoldPose;
import net.mgsx.gltf.data.GLTF;
import net.mgsx.gltf.data.scene.GLTFNode;
import net.mgsx.gltf.data.scene.GLTFSkin;
import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.scene3d.scene.Scene;
import net.mgsx.gltf.scene3d.scene.SceneAsset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Verificações de importação do personagem dentro do libGDX (gdx-gltf). Cada item vira um resultado PASS/FAIL com
 * o número medido. Nada é aprovado só porque o arquivo abriu: conta-se malhas, materiais, texturas, ossos, pesos,
 * clipes, escala e orientação, e aplica-se um clipe para confirmar que o esqueleto se move.
 */
public final class CharacterChecks {
    public static final String MEDIUM = "assets/characters/sem-limites-operador/v2/medium_1024.glb";
    public static final String CLIPS_DIR = "assets/characters/sem-limites-operador/clips/";
    /** Clipes com origem CMU documentada (os únicos aprovados). */
    public static final String[] APPROVED_CLIPS = {"walk", "walk_slouch", "run", "strafe_left", "strafe_right", "jump",
            "punch_low", "cry", "sit_down", "sit_idle", "stand_up"};
    public static final int EXPECTED_BONES = 66;

    public static final class Result {
        public final String name;
        public final boolean ok;
        public final String detail;
        Result(String name, boolean ok, String detail) {
            this.name = name;
            this.ok = ok;
            this.detail = detail;
        }
        @Override public String toString() {
            return (ok ? "PASS  " : "FAIL  ") + name + "  [" + detail + "]";
        }
    }

    public final List<Result> results = new ArrayList<>();
    public SceneAsset asset;
    public Scene scene;
    public final Map<String, Animation> clipAnimations = new HashMap<>();

    private void check(String name, boolean ok, String detail) {
        results.add(new Result(name, ok, detail));
    }

    public int failures() {
        int n = 0;
        for (Result r : results) if (!r.ok) n++;
        return n;
    }

    /** Carrega o Medium e roda as verificações estáticas. Deve ser chamado com contexto OpenGL (texturas). */
    public void run(String root) {
        FileHandle file = Gdx.files.absolute(root + "/" + MEDIUM);
        check("arquivo existe", file.exists(), file.path());
        if (!file.exists()) return;

        try {
            asset = new GLBLoader().load(file, true);
            check("GLB carregado sem erro", asset != null && asset.scene != null, "cenas=" + asset.scenes.size);
        } catch (Throwable t) {
            check("GLB carregado sem erro", false, t.toString());
            return;
        }

        GLTF data = asset.data;
        Model model = asset.scene.model;

        // malhas e primitivas
        int prims = 0;
        for (net.mgsx.gltf.data.geometry.GLTFMesh m : data.meshes) prims += m.primitives.size;
        check("malhas (GLTF)", data.meshes.size >= 1, "meshes=" + data.meshes.size + " primitivas=" + prims);
        check("malhas libGDX carregadas", asset.meshes.size > 0, "meshes=" + asset.meshes.size);

        // materiais e texturas
        check("materiais", model.materials.size > 0 && data.materials.size > 0,
                "libGDX=" + model.materials.size + " GLTF=" + data.materials.size);
        int texOk = 0, texBad = 0;
        StringBuilder texInfo = new StringBuilder();
        for (Texture t : asset.textures) {
            if (t.getWidth() > 0 && t.getHeight() > 0) texOk++; else texBad++;
        }
        int maxSide = 0;
        for (Texture t : asset.textures) maxSide = Math.max(maxSide, Math.max(t.getWidth(), t.getHeight()));
        check("texturas carregadas na GPU", asset.textures.size > 0 && texBad == 0,
                "ok=" + texOk + " ruins=" + texBad + " maior lado=" + maxSide + "px");

        // esqueleto: 66 ossos, hierarquia com raiz única
        if (data.skins.size == 0) {
            check("esqueleto (skin)", false, "nenhum skin");
            return;
        }
        GLTFSkin skin = data.skins.first();
        int joints = skin.joints.size;
        check("ossos = " + EXPECTED_BONES, joints == EXPECTED_BONES, "ossos=" + joints);
        Set<Integer> jointSet = new HashSet<>();
        for (Integer j : skin.joints) jointSet.add(j);
        Map<Integer, Integer> parent = new HashMap<>();
        for (int i = 0; i < data.nodes.size; i++) {
            GLTFNode n = data.nodes.get(i);
            if (n.children != null) for (Integer c : n.children) parent.put(c, i);
        }
        int roots = 0;
        boolean parentsOk = true;
        for (Integer j : skin.joints) {
            Integer p = parent.get(j);
            if (p == null || !jointSet.contains(p)) {
                // a raiz do esqueleto pode estar sob um nó não-osso (ex.: Armature); conta como raiz de osso
                roots++;
            }
        }
        check("hierarquia de ossos (raízes)", roots == 1, "raízes de osso=" + roots);
        check("inverseBindMatrices", skin.inverseBindMatrices != null, "ibm=" + skin.inverseBindMatrices);

        // pesos de skinning: primitivas com atributo de peso
        int skinnedMeshes = 0, unskinned = 0;
        for (Mesh m : asset.meshes) {
            if ((m.getVertexAttributes().getMask() & VertexAttributes.Usage.BoneWeight) != 0) skinnedMeshes++;
            else unskinned++;
        }
        check("skinning: malhas com pesos de osso", skinnedMeshes > 0 && unskinned == 0,
                "com pesos=" + skinnedMeshes + " sem pesos=" + unskinned);

        // escala e orientação
        ModelInstance inst = new ModelInstance(model);
        inst.calculateTransforms();
        com.badlogic.gdx.math.collision.BoundingBox bb = new com.badlogic.gdx.math.collision.BoundingBox();
        inst.calculateBoundingBox(bb);
        float height = bb.getHeight();
        check("altura do corpo entre 1,85 e 2,00 m", height >= 1.85f && height <= 2.00f,
                String.format("altura=%.3f m", height));
        check("pés no chão", Math.abs(bb.min.y) < 0.02f, String.format("y mín=%.4f", bb.min.y));
        Vector3 leftFoot = nodePos(inst, "LeftFoot");
        Vector3 leftToe = nodePos(inst, "LeftToeBase");
        Vector3 head = nodePos(inst, "Head");
        Vector3 hips = nodePos(inst, "Hips");
        check("pés voltados para +Z (ponta do pé à frente do calcanhar)",
                leftFoot != null && leftToe != null && leftToe.z > leftFoot.z,
                leftFoot == null || leftToe == null ? "ossos ausentes" : String.format("pé z=%.3f ponta z=%.3f", leftFoot.z, leftToe.z));
        check("cabeça acima do quadril (Y para cima)", head != null && hips != null && head.y > hips.y,
                head == null || hips == null ? "ossos ausentes" : String.format("quadril y=%.3f cabeça y=%.3f", hips.y, head.y));
        check("WeaponR (ponto de conexão do rifle)", nodePos(inst, "WeaponR") != null, "presente");

        // clipes: cada um deve trazer animação real que aponta para ossos do personagem
        Set<String> skeleton = new HashSet<>();
        for (Integer j : skin.joints) skeleton.add(data.nodes.get(j).name);
        for (String clip : APPROVED_CLIPS) {
            FileHandle cf = Gdx.files.absolute(root + "/" + CLIPS_DIR + "SemLimites_Operador@" + clip + ".glb");
            if (!cf.exists()) {
                check("clipe " + clip + " existe", false, cf.path());
                continue;
            }
            try {
                SceneAsset ca = new GLBLoader().load(cf, true);
                if (ca.animations.size == 0) {
                    check("clipe " + clip + " tem animação", false, "sem animação");
                    continue;
                }
                Animation a = ca.animations.first();
                int matched = 0, total = 0;
                for (NodeAnimation na : a.nodeAnimations) {
                    total++;
                    if (skeleton.contains(na.node.id)) matched++;
                }
                clipAnimations.put(clip, a);
                check("clipe " + clip + " compatível com os ossos", total > 0 && matched == total,
                        String.format("duração=%.2fs canais=%d ossos ok=%d/%d", a.duration, total, matched, total));
            } catch (Throwable t) {
                check("clipe " + clip + " carregado sem erro", false, t.toString());
            }
        }
        check("clipes aprovados carregados", clipAnimations.size() == APPROVED_CLIPS.length,
                clipAnimations.size() + "/" + APPROVED_CLIPS.length);

        // o clipe realmente move o esqueleto?
        if (clipAnimations.containsKey("walk")) {
            check("id do clipe walk: " + clipAnimations.get("walk").id, true, "id interno");
            inst.copyAnimations(java.util.Collections.singletonList(clipAnimations.get("walk")));
            com.badlogic.gdx.graphics.g3d.utils.AnimationController ac = new com.badlogic.gdx.graphics.g3d.utils.AnimationController(inst);
            ac.setAnimation(clipAnimations.get("walk").id, -1);
            ac.update(0.0f);
            inst.calculateTransforms();
            Vector3 a0 = nodePos(inst, "LeftFoot");
            ac.update(0.35f);
            inst.calculateTransforms();
            Vector3 a1 = nodePos(inst, "LeftFoot");
            float moved = a0 != null && a1 != null ? a0.dst(a1) : 0f;
            check("animação walk move o pé esquerdo", moved > 0.05f, String.format("deslocamento=%.3f m", moved));
        }

        checkHold();
    }

    /**
     * Pega de arma (IK): as mãos ficam nos pontos da arma em todos os clipes e nas transições entre eles, e os
     * cotovelos ficam dentro dos limites. Usa o mesmo {@link CharacterRig} do jogo.
     */
    private void checkHold() {
        try {
            CharacterRig rig = new CharacterRig(CharacterAssets.get());
            rig.setHold(HoldPose.rifleLowReady());
            String[] seq = {null, "walk", "run", "jump", "strafe_left", "strafe_right"};
            float[] secs = {1.0f, 1.0f, 1.0f, 3.0f, 1.0f, 1.0f};
            float worstHand = 0f, minElbow = 180f, maxElbow = 0f;
            int samples = 0;
            for (int i = 0; i < seq.length; i++) {
                if (seq[i] == null) rig.setRest();
                else rig.playClip(seq[i], 1f, 0.2f);   // a transição do clipe anterior acontece aqui
                int steps = Math.round(secs[i] * 60f);
                float worstHere = 0f, elbowHere = 0f;
                for (int s = 0; s < steps; s++) {
                    rig.update(1f / 60f, !"jump".equals(seq[i]));
                    CharacterRig.HoldReport r = rig.holdReport();
                    worstHere = Math.max(worstHere, Math.max(r.rightErrM, r.leftErrM));
                    worstHand = Math.max(worstHand, Math.max(r.rightErrM, r.leftErrM));
                    minElbow = Math.min(minElbow, Math.min(r.rightElbowDeg, r.leftElbowDeg));
                    maxElbow = Math.max(maxElbow, Math.max(r.rightElbowDeg, r.leftElbowDeg));
                    elbowHere = Math.max(elbowHere, Math.max(r.rightElbowDeg, r.leftElbowDeg));
                    samples++;
                }
                CharacterRig.HoldReport last = rig.holdReport();
                System.out.println(String.format("HOLD clipe=%s erro_max_punho=%.4f m cotovelo_max=%.1f graus "
                                + "ombro_direito: alvo=%.3f m alcançado=%.3f m (limite %.3f)",
                        seq[i] == null ? "repouso" : seq[i], worstHere, elbowHere,
                        last.rightWantM, last.rightGotM, 0.2789f + 0.2852f));
            }
            check("pega: mãos nos pontos da arma em todos os clipes e transições", worstHand < 0.01f,
                    String.format("pior erro=%.4f m em %d quadros", worstHand, samples));
            check("pega: cotovelos dentro dos limites",
                    minElbow >= TwoBoneIK.MIN_ELBOW_DEG - 0.5f && maxElbow <= TwoBoneIK.MAX_ELBOW_DEG + 0.5f,
                    String.format("cotovelos entre %.1f e %.1f graus", minElbow, maxElbow));
        } catch (Throwable t) {
            check("pega: IK sem exceção", false, t.toString());
        }
    }

    static Vector3 nodePos(ModelInstance inst, String name) {
        Node n = inst.getNode(name);
        if (n == null) return null;
        return n.globalTransform.getTranslation(new Vector3());
    }
}
