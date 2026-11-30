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
import com.badlogic.gdx.math.Quaternion;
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
    public static final String MEDIUM = "assets/characters/sem-limites-operador/v4-punho/medium_1024.glb";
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

    /** Elipse do tronco (meia-largura 0,19 m em X, meia-profundidade 0,13 m em Z). Valor < 1 = dentro do tronco. */
    static float torsoEllipse(Vector3 p, Vector3 center) {
        float a = (p.x - center.x) / 0.19f, b = (p.z - center.z) / 0.13f;
        return a * a + b * b;
    }

    /** Menor valor da elipse ao longo do segmento a→b (amostrado). */
    static float segmentMinEllipse(Vector3 a, Vector3 b, Vector3 center) {
        float min = Float.MAX_VALUE;
        Vector3 p = new Vector3();
        for (int k = 0; k <= 10; k++) {
            float t = k / 10f;
            p.set(a).lerp(b, t);
            min = Math.min(min, torsoEllipse(p, center));
        }
        return min;
    }

    static float angleDeg(Vector3 a, Vector3 b) {
        float d = Math.max(-1f, Math.min(1f, new Vector3(a).nor().dot(new Vector3(b).nor())));
        return (float) Math.toDegrees(Math.acos(d));
    }

    static float angleDeg(Quaternion a, Quaternion b) {
        float d = Math.min(1f, Math.abs(a.dot(b)));
        return (float) Math.toDegrees(2.0 * Math.acos(d));
    }

    /**
     * Pega de arma (IK), em todos os clipes e nas transições, com as seguintes medidas por quadro:
     * - erro do punho até o alvo (limite 1 cm);
     * - ângulo do cotovelo dentro dos limites do solver;
     * - cotovelo e braço superior/antebraço fora do tronco (elipse do tronco >= 1);
     * - cotovelo que não inverte de lado em relação ao polo;
     * - saltos de pose: mudança do cotovelo e dos ossos do braço entre quadros consecutivos;
     * - escala dos ossos (todas as matrizes globais com colunas de comprimento 1);
     * - efeito da pegada dos dedos (ponta do indicador se aproxima da palma).
     */
    private void checkHold() {
        try {
            String dumpRoot = System.getenv("SEMLIMITES_POSE_DIR");
            if (dumpRoot != null) {
                // referência para medir deformação: repouso dos braços SEM a pega (mesmo rig, sem IK)
                CharacterRig semPega = new CharacterRig(CharacterAssets.get());
                semPega.setRest();
                semPega.update(0f, true);
                new java.io.File(dumpRoot).mkdirs();
                semPega.dumpGlobals(new java.io.File(dumpRoot, "pose-sem-pega.json"));
            }
            CharacterRig rig = new CharacterRig(CharacterAssets.get());
            rig.setHold(HoldPose.rifleLowReady());
            Vector3 polR = new Vector3(-0.3f, -0.9f, -0.4f), polL = new Vector3(1.0f, -0.5f, -0.2f);
            String[] seq = {null, "walk", "run", null, "jump", "strafe_left", "strafe_right"};
            float[] secs = {1.0f, 1.0f, 1.0f, 1.0f, 2.8f, 1.0f, 1.0f};
            String[] arms = {"RightArm", "RightForeArm", "RightHand", "LeftArm", "LeftForeArm", "LeftHand"};
            float worstHand = 0f, minElbow = 180f, maxElbow = 0f;
            float minEllElbow = Float.MAX_VALUE, minEllArm = Float.MAX_VALUE;
            String minEllArmWhere = "-";
            float maxElbowStep = 0f, maxRotStep = 0f, maxScaleDev = 0f;
            int poleFlips = 0, samples = 0;
            Vector3 prevDirR = null, prevDirL = null;
            Quaternion[] prevRot = new Quaternion[arms.length];
            String rotWorst = "-", segWorst = "-", scaleWorst = "-";
            float segWorstVal = Float.MAX_VALUE;
            Vector3 shR = new Vector3(), shL = new Vector3(), elR = new Vector3(), elL = new Vector3(), haR = new Vector3(), haL = new Vector3();
            for (int i = 0; i < seq.length; i++) {
                if (seq[i] == null) rig.setRest();
                else rig.playClip(seq[i], 1f, 0.2f);   // a transição do clipe anterior acontece aqui
                int steps = Math.round(secs[i] * 60f);
                float worstHere = 0f, worstR = 0f, worstL = 0f;
                for (int s = 0; s < steps; s++) {
                    rig.update(1f / 60f, !"jump".equals(seq[i]));
                    samples++;
                    CharacterRig.HoldReport r = rig.holdReport();
                    worstHere = Math.max(worstHere, Math.max(r.rightErrM, r.leftErrM));
                    worstR = Math.max(worstR, r.rightErrM);
                    worstL = Math.max(worstL, r.leftErrM);
                    worstHand = Math.max(worstHand, Math.max(r.rightErrM, r.leftErrM));
                    minElbow = Math.min(minElbow, Math.min(r.rightElbowDeg, r.leftElbowDeg));
                    maxElbow = Math.max(maxElbow, Math.max(r.rightElbowDeg, r.leftElbowDeg));

                    shR.set(rig.node("RightArm").globalTransform.getTranslation(new Vector3()));
                    elR.set(rig.node("RightForeArm").globalTransform.getTranslation(new Vector3()));
                    haR.set(rig.node("RightHand").globalTransform.getTranslation(new Vector3()));
                    shL.set(rig.node("LeftArm").globalTransform.getTranslation(new Vector3()));
                    elL.set(rig.node("LeftForeArm").globalTransform.getTranslation(new Vector3()));
                    haL.set(rig.node("LeftHand").globalTransform.getTranslation(new Vector3()));
                    Vector3 spine = rig.node("Spine2").globalTransform.getTranslation(new Vector3());
                    minEllElbow = Math.min(minEllElbow, Math.min(torsoEllipse(elR, spine), torsoEllipse(elL, spine)));
                    float e1 = Math.min(segmentMinEllipse(shR, elR, spine), segmentMinEllipse(elR, haR, spine));
                    float e2 = Math.min(segmentMinEllipse(shL, elL, spine), segmentMinEllipse(elL, haL, spine));
                    if (Math.min(e1, e2) < minEllArm) {
                        minEllArmWhere = (seq[i] == null ? "repouso" : seq[i]) + " quadro " + s + (e1 < e2 ? " direito" : " esquerdo");
                    }
                    minEllArm = Math.min(minEllArm, Math.min(e1, e2));

                    // lado do cotovelo em relação ao polo: componente perpendicular ao braço deve apontar para o polo
                    Vector3 dirR = new Vector3(elR).sub(shR), dirL = new Vector3(elL).sub(shL);
                    Vector3 ax = new Vector3(haR).sub(shR).nor();
                    Vector3 perpR = new Vector3(dirR).mulAdd(ax, -dirR.dot(ax));
                    Vector3 axL = new Vector3(haL).sub(shL).nor();
                    Vector3 perpL = new Vector3(dirL).mulAdd(axL, -dirL.dot(axL));
                    if (perpR.dot(polR) <= 0f || perpL.dot(polL) <= 0f) poleFlips++;

                    if (prevDirR != null) {
                        maxElbowStep = Math.max(maxElbowStep, Math.max(angleDeg(prevDirR, dirR), angleDeg(prevDirL, dirL)));
                    }
                    prevDirR = dirR;
                    prevDirL = dirL;
                    for (int a = 0; a < arms.length; a++) {
                        Quaternion q = rig.node(arms[a]).rotation.cpy();
                        if (prevRot[a] != null) {
                            float st = angleDeg(prevRot[a], q);
                            if (st > maxRotStep) rotWorst = (seq[i] == null ? "repouso" : seq[i]) + " " + arms[a] + " quadro " + s;
                            maxRotStep = Math.max(maxRotStep, st);
                        }
                        prevRot[a] = q;
                    }
                    float dev = rig.maxScaleDeviation();
                    if (dev > maxScaleDev) scaleWorst = (seq[i] == null ? "repouso" : seq[i]) + " " + rig.worstScaleBone();
                    maxScaleDev = Math.max(maxScaleDev, dev);
                }
                CharacterRig.HoldReport last = rig.holdReport();
                String dumpDir = System.getenv("SEMLIMITES_POSE_DIR");
                if (dumpDir != null) {
                    new java.io.File(dumpDir).mkdirs();
                    rig.dumpGlobals(new java.io.File(dumpDir, "pose-" + (seq[i] == null ? "repouso" : seq[i]) + "-" + i + ".json"));
                }
                System.out.println(String.format("HOLD clipe=%s erro_max_punho=%.4f m (direita %.4f, esquerda %.4f) "
                                + "cotovelo=%.1f..%.1f graus | cotovelo_D=%.3f,%.3f,%.3f cotovelo_E=%.3f,%.3f,%.3f",
                        seq[i] == null ? "repouso" : seq[i], worstHere, worstR, worstL, minElbow, maxElbow,
                        elR.x, elR.y, elR.z, elL.x, elL.y, elL.z));
            }
            check("pega: mãos nos pontos da arma em todos os clipes e transições (erro <= 1 cm)", worstHand < 0.01f,
                    String.format("pior erro=%.4f m em %d quadros", worstHand, samples));
            check("pega: cotovelos dentro dos limites do solver",
                    minElbow >= TwoBoneIK.MIN_ELBOW_DEG - 0.5f && maxElbow <= TwoBoneIK.MAX_ELBOW_DEG + 0.5f,
                    String.format("cotovelos entre %.1f e %.1f graus", minElbow, maxElbow));
            check("pega: cotovelos fora do volume do tronco", minEllElbow >= 1.0f,
                    String.format("menor valor da elipse do tronco no cotovelo = %.2f (>= 1 = fora)", minEllElbow));
            check("pega: braço superior e antebraço fora do tronco", minEllArm >= 1.0f,
                    String.format("menor valor da elipse ao longo dos ossos = %.2f em %s (>= 1 = fora)", minEllArm, minEllArmWhere));
            System.out.println("DIAG maior salto de rotação: " + rotWorst + " = " + String.format("%.2f", maxRotStep) + " graus");
            System.out.println("DIAG maior desvio de escala: " + scaleWorst + " = " + String.format("%.4f", maxScaleDev));
            check("pega: cotovelo não inverte de lado em relação ao polo", poleFlips == 0,
                    String.format("quadros com inversão = %d de %d", poleFlips, samples));
            check("pega: sem saltos de pose entre quadros (cotovelo < 10 graus por quadro)", maxElbowStep < 10f,
                    String.format("maior variação do cotovelo = %.2f graus por quadro", maxElbowStep));
            check("pega: sem saltos de pose nos ossos do braço (< 10 graus por quadro)", maxRotStep < 10f,
                    String.format("maior variação de rotação = %.2f graus por quadro", maxRotStep));
            check("escala dos ossos preservada (colunas da matriz global = 1)", maxScaleDev < 1e-3f,
                    String.format("maior desvio = %.6f", maxScaleDev));

            // efeito da pegada dos dedos: a ponta do indicador deve se aproximar da palma (com a curvatura ligada)
            float withCurl = rig.fingerTipToPalmM("Right"), leftWithCurl = rig.fingerTipToPalmM("Left");
            rig.setFingersOn(false);
            rig.update(0f, false);
            float without = rig.fingerTipToPalmM("Right"), leftWithout = rig.fingerTipToPalmM("Left");
            check("dedos: indicador direito se curva sobre a arma (>= 1 cm)", without - withCurl >= 0.01f,
                    String.format("ponta-palma: com curvatura %.3f m, sem %.3f m", withCurl, without));
            check("dedos: indicador esquerdo se curva sobre o guarda-mão (>= 1 cm)", leftWithout - leftWithCurl >= 0.01f,
                    String.format("ponta-palma: com curvatura %.3f m, sem %.3f m", leftWithCurl, leftWithout));
            rig.setFingersOn(true);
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
