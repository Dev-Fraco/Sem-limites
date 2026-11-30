package com.semlimites.character;

import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Animation;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.utils.AnimationController;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.semlimites.ik.TwoBoneIK;
import com.semlimites.weapons.HoldPose;
import net.mgsx.gltf.scene3d.scene.Scene;

import java.util.Map;

/**
 * Uma instância do personagem (jogador ou bot). Tem o próprio {@link ModelInstance} (transformações de ossos),
 * o próprio {@link AnimationController} e a própria pose: nada é compartilhado com outra instância, só o modelo
 * e os clipes do cache.
 *
 * Modos:
 * - CLIP: um clipe aprovado toca (AnimationController, com transição entre clipes).
 * - REST: pose estática de repouso (bind com os braços soltos). Sem clipe.
 * Ao trocar de modo, a pose anterior é misturada até a nova ao longo de BLEND_S, evitando saltos.
 * Os pés são fixados ao chão a cada quadro (exceto durante o pulo), para não flutuar nem afundar.
 */
public final class CharacterRig {
    public enum Mode { CLIP, REST }

    public static final float BLEND_S = 0.22f;
    /** Ossos que definem o contato com o chão. */
    static final String[] FOOT_BONES = {"LeftFoot", "RightFoot", "LeftToeBase", "RightToeBase", "LeftToe_End", "RightToe_End"};

    private final CharacterAssets assets;
    public final Scene scene;
    public final ModelInstance inst;
    private final AnimationController controller;
    /** Todos os nós da hierarquia, achatados (ModelInstance.nodes guarda só os raízes). */
    private final Array<Node> nodes = new Array<>();
    private final int n;

    // poses por nó (T, R, S): repouso (calculado uma vez), pose capturada no início da mistura, pose atual
    private final Vector3[] restT, snapT, tmpT;
    private final Quaternion[] restR, snapR, tmpR;
    private final Vector3[] restS, snapS, tmpS;

    private Mode mode = Mode.REST;
    private String clipName;
    private AnimationController.AnimationDesc desc;
    private float blendLeft;           // tempo restante da mistura (s); 0 = sem mistura
    private boolean hasSnapshot;

    private float x, z, yaw;           // posição no chão e rotação (graus, em torno de Y)
    private float rootY;

    /** Pega de arma ativa: braços e mãos seguem a arma por IK a cada quadro. Null = sem IK. */
    private HoldPose hold;

    /** Diagnóstico do último quadro com IK: erro do punho até o alvo (m) e ângulo interno do cotovelo (graus). */
    public static final class HoldReport {
        public float rightErrM, leftErrM, rightElbowDeg, leftElbowDeg;
        /** Distância ombro→alvo pedido e ombro→punho resultante (m): alvo fora de alcance aparece aqui. */
        public float rightWantM, rightGotM, leftWantM, leftGotM;
    }
    private final HoldReport report = new HoldReport();
    /** Polos do cotovelo (direção para onde ele dobra): para fora e para trás, com a pose de repouso. */
    private static final Vector3 RIGHT_POLE = new Vector3(-0.3f, -1f, -0.5f);
    private static final Vector3 LEFT_POLE = new Vector3(0.3f, -1f, -0.5f);

    /** Cria a instância a partir do cache. Não carrega nada do disco. */
    public CharacterRig(CharacterAssets assets) {
        this.assets = assets;
        this.scene = new Scene(assets.model.scene);
        this.inst = scene.modelInstance;
        flatten(inst.nodes, nodes);
        this.n = nodes.size;
        inst.copyAnimations(assets.clips());               // clipes ligados aos ossos desta instância
        this.controller = new AnimationController(inst);

        restT = new Vector3[n]; snapT = new Vector3[n]; tmpT = new Vector3[n];
        restR = new Quaternion[n]; snapR = new Quaternion[n]; tmpR = new Quaternion[n];
        restS = new Vector3[n]; snapS = new Vector3[n]; tmpS = new Vector3[n];
        for (int i = 0; i < n; i++) {
            restT[i] = new Vector3(); snapT[i] = new Vector3(); tmpT[i] = new Vector3();
            restR[i] = new Quaternion(); snapR[i] = new Quaternion(); tmpR[i] = new Quaternion();
            restS[i] = new Vector3(); snapS[i] = new Vector3(); tmpS[i] = new Vector3();
        }
        inst.calculateTransforms();
        captureRest();
        applyRestArms();
        writeNodes(restT, restR, restS);
        inst.calculateTransforms();
    }

    private static void flatten(Iterable<Node> roots, Array<Node> out) {
        for (Node r : roots) {
            out.add(r);
            flatten(r.getChildren(), out);
        }
    }

    private void captureRest() {
        for (int i = 0; i < n; i++) {
            Node node = nodes.get(i);
            restT[i].set(node.translation);
            restR[i].set(node.rotation);
            restS[i].set(node.scale);
        }
    }

    /**
     * Pose de repouso: braços soltos ao longo do corpo, com cotovelos levemente flexionados. Calculada a partir do
     * esqueleto (direções reais dos ossos), não de uma imagem. Só mexe nos ossos dos braços.
     */
    private void applyRestArms() {
        for (String side : new String[]{"Left", "Right"}) {
            float s = side.equals("Left") ? 1f : -1f;
            Node upper = inst.getNode(side + "Arm");
            Node fore = inst.getNode(side + "ForeArm");
            if (upper == null || fore == null) continue;
            // direção atual (mundo do modelo) do braço e do antebraço
            Vector3 p0 = upper.globalTransform.getTranslation(new Vector3());
            Vector3 p1 = fore.globalTransform.getTranslation(new Vector3());
            Vector3 p2 = fore.getChild(0) != null ? fore.getChild(0).globalTransform.getTranslation(new Vector3()) : p1;
            Vector3 dirUpper = new Vector3(p1).sub(p0).nor();
            Vector3 dirFore = new Vector3(p2).sub(p1).nor();
            // alvos: braço para baixo e para fora; antebraço dobrado levemente à frente
            Vector3 tUpper = new Vector3(s * 0.25f, -0.97f, 0f).nor();
            Vector3 tFore = new Vector3(s * 0.15f, -0.75f, 0.55f).nor();
            Quaternion gUpper = upper.globalTransform.getRotation(new Quaternion());
            Quaternion gFore = fore.globalTransform.getRotation(new Quaternion());
            Quaternion qUpper = new Quaternion().setFromCross(dirUpper, tUpper);
            Quaternion qFore = new Quaternion().setFromCross(dirFore, tFore);
            Quaternion newUpper = new Quaternion(qUpper).mul(gUpper);
            Quaternion newFore = new Quaternion(qFore).mul(gFore);
            Quaternion parentUpper = upper.getParent() != null
                    ? upper.getParent().globalTransform.getRotation(new Quaternion()) : new Quaternion();
            Quaternion parentFore = fore.getParent().globalTransform.getRotation(new Quaternion());
            int iu = nodes.indexOf(upper, true), ifo = nodes.indexOf(fore, true);
            restR[iu].set(new Quaternion(parentUpper).conjugate().mul(newUpper).nor());
            restR[ifo].set(new Quaternion(parentFore).conjugate().mul(newFore).nor());
        }
    }

    /** Clipe aprovado sem a pose de repouso. Troca ocorre com transição do AnimationController. */
    public void playClip(String name, float speed, float transitionS) {
        if (name == null) {
            setRest();
            return;
        }
        boolean changed = mode != Mode.CLIP || !name.equals(clipName);
        if (changed) {
            beginBlend();
            Animation a = assets.clip(name);
            desc = controller.animate(a.id, -1, speed, null, transitionS);
            clipName = name;
            mode = Mode.CLIP;
        }
        if (desc != null) desc.speed = speed;
    }

    /** Volta à pose de repouso (com mistura). */
    public void setRest() {
        if (mode == Mode.REST) return;
        beginBlend();
        mode = Mode.REST;
        clipName = null;
        desc = null;
    }

    private void beginBlend() {
        // captura a pose atualmente aplicada nos ossos
        for (int i = 0; i < n; i++) {
            Node node = nodes.get(i);
            snapT[i].set(node.translation);
            snapR[i].set(node.rotation);
            snapS[i].set(node.scale);
        }
        blendLeft = BLEND_S;
        hasSnapshot = true;
    }

    /** Um quadro de animação: avança o clipe (se houver), mistura, fixa os pés e atualiza as transformações. */
    public void update(float dt, boolean planted) {
        if (mode == Mode.CLIP) {
            controller.update(dt);
            copyNodesTo(tmpT, tmpR, tmpS);
        } else {
            copyFrom(restT, restR, restS, tmpT, tmpR, tmpS);
        }
        if (hasSnapshot && blendLeft > 0f) {
            blendLeft = Math.max(0f, blendLeft - dt);
            float w = 1f - blendLeft / BLEND_S;
            w = w * w * (3f - 2f * w);                      // suavização
            for (int i = 0; i < n; i++) {
                snapT[i].lerp(tmpT[i], w);
                tmpT[i].set(snapT[i]);
                snapR[i].slerp(tmpR[i], w);
                tmpR[i].set(snapR[i]);
                snapS[i].lerp(tmpS[i], w);
                tmpS[i].set(snapS[i]);
            }
            if (blendLeft == 0f) hasSnapshot = false;
        }
        writeNodes(tmpT, tmpR, tmpS);
        inst.calculateTransforms();
        // IK depois da animação e antes de fixar os pés: os braços seguem a arma, o resto segue o clipe
        if (hold != null) applyHold();
        if (planted) rootY = -lowestFootY();
        applyRoot();
    }

    /**
     * Define a pega de arma (null remove o IK e os braços voltam ao clipe ou ao repouso).
     * Confere os ossos exigidos pela pega: falha cedo se o rig não tiver algum.
     */
    public void setHold(HoldPose pose) {
        if (pose != null) {
            for (String b : new String[]{pose.anchorBone, pose.socketBone,
                    "RightArm", "RightForeArm", "RightHand", "LeftArm", "LeftForeArm", "LeftHand"}) {
                if (inst.getNode(b) == null) throw new IllegalArgumentException("osso ausente no rig: " + b);
            }
        }
        this.hold = pose;
    }

    public HoldPose hold() { return hold; }

    /**
     * IK da pega: a empunhadura direita vem da arma (o punho segura a empunhadura), a dianteira fica na mão
     * esquerda, e cada braço é resolvido em dois ossos com cotovelo dentro dos limites.
     */
    private void applyHold() {
        Node anchor = inst.getNode(hold.anchorBone);
        Node socket = inst.getNode(hold.socketBone);
        Vector3 grip = anchor.globalTransform.getTranslation(new Vector3()).add(hold.gripOffset);
        Matrix4 weapon = hold.weaponFrame(grip, new Matrix4());          // arma no modelo
        // mão direita: a arma está presa ao socket, então a mão = arma * inversa(socket na mão)
        Matrix4 rightHand = new Matrix4(weapon).mul(new Matrix4(socket.localTransform).inv());
        solveArm("Right", rightHand.getTranslation(new Vector3()), RIGHT_POLE,
                rightHand.getRotation(new Quaternion()), null);
        // mão esquerda: segura a empunhadura dianteira, com os dedos ao longo do cano
        Vector3 foreGrip = hold.foreGripLocal(new Vector3()).mul(weapon);
        Vector3 barrel = new Vector3(hold.barrelLocal).rot(weapon).nor();
        solveArm("Left", foreGrip, LEFT_POLE, null, barrel);
        inst.calculateTransforms();
    }

    /**
     * Resolve um braço (ombro, cotovelo, punho) até o punho chegar a {@code target}, ou o mais perto possível.
     * Se {@code handRot} não for nulo, a mão recebe essa orientação; senão, o eixo da mão (dedos) aponta para
     * {@code fingerDir}.
     */
    private void solveArm(String side, Vector3 target, Vector3 pole, Quaternion handRot, Vector3 fingerDir) {
        Node upper = inst.getNode(side + "Arm");
        Node fore = inst.getNode(side + "ForeArm");
        Node hand = inst.getNode(side + "Hand");

        Vector3 shoulder = upper.globalTransform.getTranslation(new Vector3());
        float l1 = fore.globalTransform.getTranslation(new Vector3()).dst(shoulder);
        float l2 = hand.globalTransform.getTranslation(new Vector3()).dst(fore.globalTransform.getTranslation(new Vector3()));
        Vector3 elbow = new Vector3(), reach = new Vector3();
        TwoBoneIK.solve(shoulder, target, l1, l2, pole, elbow, reach);

        // 1) braço: gira o osso do braço para o cotovelo ir até 'elbow'
        Vector3 elbow0 = fore.globalTransform.getTranslation(new Vector3());
        Quaternion dU = rotationBetween(
                new Vector3(elbow0).sub(shoulder).nor(), new Vector3(elbow).sub(shoulder).nor());
        setGlobalRotation(upper, new Quaternion(dU).mul(upper.globalTransform.getRotation(new Quaternion())));
        inst.calculateTransforms();

        // 2) antebraço: gira para o punho ir até 'reach' (o cotovelo já está em 'elbow')
        Vector3 e1 = fore.globalTransform.getTranslation(new Vector3());
        Vector3 h1 = hand.globalTransform.getTranslation(new Vector3());
        Quaternion dF = rotationBetween(
                new Vector3(h1).sub(e1).nor(), new Vector3(reach).sub(e1).nor());
        setGlobalRotation(fore, new Quaternion(dF).mul(fore.globalTransform.getRotation(new Quaternion())));
        inst.calculateTransforms();

        // 3) mão
        if (handRot != null) {
            setGlobalRotation(hand, handRot);
        } else if (fingerDir != null) {
            Vector3 fingersNow = new Vector3(0f, 1f, 0f).rot(hand.globalTransform).nor();
            Quaternion dH = rotationBetween(fingersNow, fingerDir);
            setGlobalRotation(hand, new Quaternion(dH).mul(hand.globalTransform.getRotation(new Quaternion())));
        }
        inst.calculateTransforms();

        // diagnóstico: erro do punho e ângulo do cotovelo, medidos no resultado final
        Vector3 handNow = hand.globalTransform.getTranslation(new Vector3());
        Vector3 elbowNow = fore.globalTransform.getTranslation(new Vector3());
        float err = handNow.dst(target);
        float ang = (float) Math.toDegrees(Math.acos(clampUnit(
                new Vector3(shoulder).sub(elbowNow).nor().dot(new Vector3(handNow).sub(elbowNow).nor()))));
        float want = shoulder.dst(target), got = shoulder.dst(handNow);
        if (side.equals("Right")) {
            report.rightErrM = err;
            report.rightElbowDeg = ang;
            report.rightWantM = want;
            report.rightGotM = got;
        } else {
            report.leftErrM = err;
            report.leftElbowDeg = ang;
            report.leftWantM = want;
            report.leftGotM = got;
        }
    }

    private static float clampUnit(float v) {
        return Math.max(-1f, Math.min(1f, v));
    }

    /** Última medida do IK (valores válidos depois de um quadro com pega). */
    public HoldReport holdReport() { return report; }

    /**
     * Rotação mínima que leva {@code from} a {@code to} (ambos unitários). Trata o caso em que são quase opostos:
     * o produto vetorial vira zero e {@code setFromCross} devolveria identidade (osso sem girar). Nesse caso gira
     * 180° em torno de um eixo perpendicular a {@code from}.
     */
    static Quaternion rotationBetween(Vector3 from, Vector3 to) {
        if (from.dot(to) < -0.9999f) {
            Vector3 axis = new Vector3(1f, 0f, 0f).crs(from);
            if (axis.len2() < 1e-6f) axis.set(0f, 1f, 0f).crs(from);
            return new Quaternion(axis.nor(), 180f);
        }
        return new Quaternion().setFromCross(from, to);
    }

    /**
     * Ajusta a rotação local do osso para que a rotação global seja {@code qGlobal}.
     *
     * Atenção: o libGDX não recalcula a matriz local de um osso animado (o AnimationController marca o nó como
     * animado) a partir de translation/rotation/scale. Por isso a matriz local em cache também é atualizada aqui;
     * sem isso, a rotação do IK seria ignorada nos clipes.
     */
    private static void setGlobalRotation(Node node, Quaternion qGlobal) {
        Node parent = node.getParent();
        Quaternion parentRot = parent == null ? new Quaternion()
                : parent.globalTransform.getRotation(new Quaternion());
        node.rotation.set(new Quaternion(parentRot).conjugate().mul(qGlobal)).nor();
        node.localTransform.set(node.translation, node.rotation, node.scale);
    }

    private void copyNodesTo(Vector3[] t, Quaternion[] r, Vector3[] s) {
        for (int i = 0; i < n; i++) {
            Node node = nodes.get(i);
            t[i].set(node.translation);
            r[i].set(node.rotation);
            s[i].set(node.scale);
        }
    }

    private static void copyFrom(Vector3[] t0, Quaternion[] r0, Vector3[] s0, Vector3[] t, Quaternion[] r, Vector3[] s) {
        for (int i = 0; i < t0.length; i++) {
            t[i].set(t0[i]);
            r[i].set(r0[i]);
            s[i].set(s0[i]);
        }
    }

    private void writeNodes(Vector3[] t, Quaternion[] r, Vector3[] s) {
        for (int i = 0; i < n; i++) {
            Node node = nodes.get(i);
            node.translation.set(t[i]);
            node.rotation.set(r[i]);
            node.scale.set(s[i]);
        }
    }

    /** Menor altura (modelo) dos pés, usando as cabeças e pontas dos ossos do pé. */
    public float lowestFootY() {
        float min = Float.MAX_VALUE;
        for (String b : FOOT_BONES) {
            Node node = inst.getNode(b);
            if (node == null) continue;
            float y = node.globalTransform.getTranslation(new Vector3()).y;
            if (y < min) min = y;
        }
        return min == Float.MAX_VALUE ? 0f : min;
    }

    /** Posiciona o personagem no chão: x, z e rotação em torno de Y (graus). */
    public void setPlacement(float x, float z, float yawDeg) {
        this.x = x;
        this.z = z;
        this.yaw = yawDeg;
    }

    private void applyRoot() {
        inst.transform.idt().translate(x, rootY, z).rotate(Vector3.Y, yaw);
    }

    /** Posição mundial de cada osso (cabeça do osso), para hitboxes e para a mira. Preenche {@code out}. */
    public void bonePositions(Map<String, Vector3> out) {
        out.clear();
        for (int i = 0; i < n; i++) {
            Node node = nodes.get(i);
            if (node.id == null || node.id.isEmpty()) continue;
            Vector3 p = node.globalTransform.getTranslation(new Vector3());
            p.mul(inst.transform);
            out.put(node.id, p);
        }
    }

    /** Deslocamento vertical da raiz (pés no chão). Para diagnóstico. */
    public float rootYValue() {
        return rootY;
    }

    public Node node(String name) {
        return inst.getNode(name);
    }

    public Mode mode() { return mode; }
    public String clipName() { return clipName; }
    public float x() { return x; }
    public float z() { return z; }
    public float yawDeg() { return yaw; }

    /** Descarta o que é só desta instância (o modelo e os clipes são do cache). */
    public void dispose() {
        controller.setAnimation(null);
    }
}
