package com.semlimites.character;

import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Animation;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.utils.AnimationController;
import com.badlogic.gdx.math.MathUtils;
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
    /** Folga entre o osso mais à frente e o chão quando deitado (m): cobre a espessura do peito. */
    static final float LYING_CLEARANCE_M = 0.12f;
    private final Vector3 tmpZ = new Vector3();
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
    /** Altura extra da raiz (m), para saltos procedurais: somada aos pés quando o personagem não está deitado. */
    private float hopM;
    /** Deitado (de bruços): a raiz gira 90° em X e a altura é ajustada para o corpo encostar no chão. */
    private boolean lying;

    /** Pega de arma ativa: braços e mãos seguem a arma por IK a cada quadro. Null = sem IK. */
    private HoldPose hold;

    /** Diagnóstico do último quadro com IK: erro do punho até o alvo (m) e ângulo interno do cotovelo (graus). */
    public static final class HoldReport {
        public float rightErrM, leftErrM, rightElbowDeg, leftElbowDeg;
        /** Distância ombro→alvo pedido e ombro→punho resultante (m): alvo fora de alcance aparece aqui. */
        public float rightWantM, rightGotM, leftWantM, leftGotM;
    }
    private final HoldReport report = new HoldReport();
    /**
     * Polos do cotovelo: direção para onde o cotovelo dobra. Escolhidos por geometria (ver a análise em
     * docs/integracao/pega-fuzil.md): o cotovelo fica para fora do tronco. O polo antigo (0,3; -1; -0,5) colocava o
     * cotovelo esquerdo dentro do tronco, em x = 0,17 m; a meia-largura do tronco é 0,19 m.
     */
    private static final Vector3 RIGHT_POLE = new Vector3(0.0f, -1.0f, 1.0f);
    private static final Vector3 LEFT_POLE = new Vector3(1.0f, -0.5f, 0.0f);

    /** Dedos: polegar, indicador, médio, anelar, mindinho. Fração da curvatura em MCP, PIP e DIP. */
    private static final String[] FINGERS = {"Thumb", "Index", "Middle", "Ring", "Pinky"};
    private static final float[] JOINT_SHARE = {0.9f, 1.0f, 0.7f};
    private static final float PROBE_DEG = 25f;
    /** Eixo de curvatura de cada dedo (no referencial local do osso), por lado. Descoberto em setHold. */
    private final Vector3[][] fingerAxis = new Vector3[2][5];
    private final float[][] fingerSign = new float[2][5];
    private boolean fingersOn = true;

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
        bindLen = new float[n][3];
        for (int i = 0; i < n; i++) {
            float[] v = nodes.get(i).globalTransform.val;
            for (int c = 0; c < 3; c++) bindLen[i][c] = (float) Math.sqrt(v[c * 4] * v[c * 4] + v[c * 4 + 1] * v[c * 4 + 1] + v[c * 4 + 2] * v[c * 4 + 2]);
        }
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
            // a transição entre clipes é feita pela mistura deste rig (BLEND_S, com instantâneo da pose anterior).
            // O controlador não mistura por conta própria: evita dupla mistura e que ele leia a pose que escrevemos.
            desc = controller.animate(a.id, -1, speed, null, 0f);
            clipName = name;
            mode = Mode.CLIP;
        }
        if (desc != null) desc.speed = speed;
    }

    /** Corta a mistura em andamento: a pose passa direto para a nova, sem transição (ex.: deitar instantâneo). */
    public void snapPose() {
        blendLeft = 0f;
        hasSnapshot = false;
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
        // captura a pose atualmente aplicada nos ossos (pela matriz local, como em copyNodesTo)
        for (int i = 0; i < n; i++) {
            decompose(nodes.get(i), snapT[i], snapR[i], snapS[i]);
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
            // peso calculado antes de avançar o tempo: o primeiro quadro da mistura começa em zero (sem degrau de pose)
            float w = 1f - blendLeft / BLEND_S;
            blendLeft = Math.max(0f, blendLeft - dt);
            w = w * w * (3f - 2f * w);                      // suavização
            for (int i = 0; i < n; i++) {
                snapT[i].lerp(tmpT[i], w);
                tmpT[i].set(snapT[i]);
                snapR[i].slerp(tmpR[i], w).nor();   // slerp pode devolver norma < 1 para ângulos pequenos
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
        applyLegs();
        if (lying) rootY = frontmostZ() + LYING_CLEARANCE_M;
        else if (planted) rootY = -lowestFootY() + hopM;
        applyRoot();
    }

    /** Altura do salto (m) para o próximo quadro: 0 = pés no chão. */
    public void setHop(float m) {
        hopM = m;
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
        if (pose != null) probeFingers();
    }

    public HoldPose hold() { return hold; }

    /** Comprimento das colunas de cada matriz global no bind (referência para medir escala). */
    private float[][] bindLen;

    /** Maior desvio, em qualquer osso, das colunas da matriz global em relação ao bind (0 = escala preservada). */
    public float maxScaleDeviation() {
        float worst = 0f;
        for (int i = 0; i < n; i++) {
            float[] v = nodes.get(i).globalTransform.val;
            for (int c = 0; c < 3; c++) {
                float len = (float) Math.sqrt(v[c * 4] * v[c * 4] + v[c * 4 + 1] * v[c * 4 + 1] + v[c * 4 + 2] * v[c * 4 + 2]);
                worst = Math.max(worst, Math.abs(len - bindLen[i][c]));
            }
        }
        return worst;
    }

    /** Diagnóstico: nome e desvio do osso com maior variação de escala em relação ao bind. */
    public String worstScaleBone() {
        String name = "-";
        float worst = 0f;
        for (int i = 0; i < n; i++) {
            float[] v = nodes.get(i).globalTransform.val;
            for (int c = 0; c < 3; c++) {
                float len = (float) Math.sqrt(v[c * 4] * v[c * 4] + v[c * 4 + 1] * v[c * 4 + 1] + v[c * 4 + 2] * v[c * 4 + 2]);
                float dev = Math.abs(len - bindLen[i][c]);
                if (dev > worst) {
                    worst = dev;
                    StringBuilder chain = new StringBuilder();
                    for (Node q = nodes.get(i); q != null; q = q.getParent()) {
                        Vector3 ls = new Vector3();
                        q.localTransform.getScale(ls);
                        chain.append(q.id).append("[local ").append(String.format("%.3f,%.3f,%.3f", ls.x, ls.y, ls.z)).append(" scale ").append(String.format("%.3f,%.3f,%.3f", q.scale.x, q.scale.y, q.scale.z)).append("] ");
                    }
                    name = chain.toString();
                }
            }
        }
        return name;
    }

    /** Distância, em metros, da ponta do indicador até o centro da palma (média das articulações de base). */
    public float fingerTipToPalmM(String side) {
        Vector3 palm = new Vector3();
        int count = 0;
        for (String f : new String[]{"Index", "Middle", "Ring", "Pinky"}) {
            Node mcp = inst.getNode(side + "Hand" + f + "1");
            if (mcp != null) { palm.add(mcp.globalTransform.getTranslation(new Vector3())); count++; }
        }
        Node tip = inst.getNode(side + "HandIndex4");
        if (count == 0 || tip == null) return Float.NaN;
        palm.scl(1f / count);
        return tip.globalTransform.getTranslation(new Vector3()).dst(palm);
    }

    /** Liga ou desliga a pegada dos dedos (diagnóstico: compara a mão com e sem curvatura). */
    public void setFingersOn(boolean on) { this.fingersOn = on; }

    /**
     * Descobre, para cada dedo, em que eixo e sentido ele se curva em direção à palma. Testa X e Z, nos dois sentidos,
     * e escolhe o que aproxima a ponta da palma. Assim o sentido vem do próprio esqueleto, não de uma convenção.
     */
    private void probeFingers() {
        for (int s = 0; s < 2; s++) {
            String side = s == 0 ? "Right" : "Left";
            Vector3 palm = new Vector3();
            int mcpCount = 0;
            for (String f : new String[]{"Index", "Middle", "Ring", "Pinky"}) {
                Node mcp = inst.getNode(side + "Hand" + f + "1");
                if (mcp != null) { palm.add(mcp.globalTransform.getTranslation(new Vector3())); mcpCount++; }
            }
            if (mcpCount == 0) continue;
            palm.scl(1f / mcpCount);
            for (int f = 0; f < FINGERS.length; f++) {
                Node base = inst.getNode(side + "Hand" + FINGERS[f] + "1");
                Node tip = inst.getNode(side + "Hand" + FINGERS[f] + "4");
                if (base == null || tip == null) continue;
                int bi = nodes.indexOf(base, true);
                Quaternion saved = new Quaternion(base.rotation);
                Vector3 bestAxis = new Vector3(1, 0, 0);
                float bestSign = 1f, bestDist = Float.MAX_VALUE;
                for (Vector3 axis : new Vector3[]{new Vector3(1, 0, 0), new Vector3(0, 0, 1)}) {
                    for (float sign : new float[]{1f, -1f}) {
                        base.rotation.set(restR[bi]).mul(new Quaternion(axis, sign * PROBE_DEG)).nor();
                        base.localTransform.set(base.translation, base.rotation, base.scale);
                        inst.calculateTransforms();
                        float d = tip.globalTransform.getTranslation(new Vector3()).dst(palm);
                        if (d < bestDist) { bestDist = d; bestAxis = axis; bestSign = sign; }
                    }
                }
                fingerAxis[s][f] = bestAxis;
                fingerSign[s][f] = bestSign;
                base.rotation.set(saved);
                base.localTransform.set(base.translation, base.rotation, base.scale);
            }
        }
        inst.calculateTransforms();
    }

    /** Curva os dedos sobre a arma, a partir da pose de repouso dos dedos (sem acumular entre quadros). */
    private void applyFingers(HoldPose pose) {
        for (int s = 0; s < 2; s++) {
            String side = s == 0 ? "Right" : "Left";
            float[] curl = s == 0 ? pose.rightCurlDeg : pose.leftCurlDeg;
            for (int f = 0; f < FINGERS.length; f++) {
                if (fingerAxis[s][f] == null) continue;   // dedo ausente no rig: sem curvatura
                for (int j = 0; j < 3; j++) {
                    Node bone = inst.getNode(side + "Hand" + FINGERS[f] + (j + 1));
                    if (bone == null) continue;
                    int bi = nodes.indexOf(bone, true);
                    float deg = fingersOn ? curl[f] * JOINT_SHARE[j] * fingerSign[s][f] : 0f;
                    bone.rotation.set(restR[bi]).mul(new Quaternion(fingerAxis[s][f], deg)).nor();
                    bone.localTransform.set(bone.translation, bone.rotation, bone.scale);
                }
            }
        }
    }

    /** Postura de ombro: 0 = pega baixa (repouso de combate), 1 = coronha no ombro, cano na direção da mira. */
    private float aimBlend;
    /** Direção da mira no modelo (unitária). Usada quando o blend é maior que zero. */
    private final Vector3 aimDirModel = new Vector3(0f, 0f, 1f);
    /** Recuo do disparo: cano sobe (graus) e arma recua (m). Zero fora do disparo. */
    private float recoilPitchDeg, recoilBackM;
    /** Corrida com a arma: 0 = pega normal, 1 = arma apontada para cima, empunhadura na altura da cintura. */
    private float runBlend;
    /** Pernas no salto (inclinadas para trás): 0 = normal, 1 = totalmente inclinadas. */
    private float legBackBlend;
    /** Agachar: 0 = em pé, 1 = agachado (coxas para a frente, joelhos dobrados). */
    private float crouchBlend;
    /** Empunhadura direita na corrida, relativa ao ombro (m): um pouco à frente e abaixo da cintura. */
    static final Vector3 RUN_GRIP_OFFSET = new Vector3(-0.05f, -0.40f, 0.30f);
    /** Cano para cima no modelo (corrida). */
    static final Vector3 UP_MODEL = new Vector3(0f, 1f, 0f);
    /** Inclinação das coxas no salto (graus, para trás) e a flexão de agachar (coxa e perna, graus). */
    static final float LEG_BACK_DEG = 35f, CROUCH_THIGH_DEG = 40f, CROUCH_SHIN_DEG = -70f;
    static final float AIM_FOREGRIP_M = 0.18f;
    static final float SHOULDER_STOCK_UP_M = 0.09f;
    static final float SHOULDER_STOCK_BACK_M = 0.03f;
    /** Para dentro do corpo (em direção ao centro), no lado do ombro direito. */
    static final float SHOULDER_STOCK_IN_M = 0.03f;
    /** Polo do cotovelo direito na mira: cotovelo para baixo e para fora, como num fuzil no ombro. */
    static final Vector3 RIGHT_POLE_AIM = new Vector3(-0.6f, -1.0f, 0.2f);

    /**
     * Postura de ombro: {@code blend} de 0 (pega baixa) a 1 (coronha no ombro). {@code aimDirWorld} é a direção da mira
     * no mundo; é convertida para o modelo (o rig pode estar girado). Sem pega, não faz nada.
     */
    public void setAimPose(float blend, Vector3 aimDirWorld) {
        aimBlend = MathUtils.clamp(blend, 0f, 1f);
        Matrix4 inv = new Matrix4(inst.transform).inv();
        aimDirModel.set(aimDirWorld).rot(inv).nor();
    }

    /** Corrida com a arma: {@code blend} de 0 (pega normal) a 1 (cano para cima, empunhadura na cintura). */
    public void setRunBlend(float blend) {
        runBlend = MathUtils.clamp(blend, 0f, 1f);
    }

    /** Pernas: {@code legBack} inclina as coxas para trás (salto); {@code crouch} dobra as pernas (agachar). De 0 a 1. */
    public void setLegPose(float legBack, float crouch) {
        legBackBlend = MathUtils.clamp(legBack, 0f, 1f);
        crouchBlend = MathUtils.clamp(crouch, 0f, 1f);
    }

    /** Recuo do disparo (cano sobe em graus; arma recua em metros). Zero para remover. */
    public void setRecoil(float pitchDeg, float backM) {
        recoilPitchDeg = pitchDeg;
        recoilBackM = Math.max(0f, backM);
    }

    public float aimBlend() { return aimBlend; }

    /** Posição mundial da ponta do cano (socket "Muzzle"): de onde saem o clarão, o traçador e a bala. */
    public Vector3 muzzleWorld(Vector3 out) {
        Node socket = inst.getNode(hold.socketBone);
        Vector3 m = new Vector3(HoldPose.MUZZLE_SOCKET_LOCAL).mul(socket.globalTransform);
        return out.set(m).mul(inst.transform);
    }

    /** Posição mundial da ponta da coronha (socket virtual "Stock"). */
    public Vector3 stockWorld(Vector3 out) {
        Node socket = inst.getNode(hold.socketBone);
        Vector3 m = new Vector3(HoldPose.STOCK_SOCKET_LOCAL).mul(socket.globalTransform);
        return out.set(m).mul(inst.transform);
    }

    /**
     * IK da pega: a empunhadura direita vem da arma (o punho segura a empunhadura), a dianteira fica na mão
     * esquerda, e cada braço é resolvido em dois ossos com cotovelo dentro dos limites.
     */
    private void applyHold() {
        Node anchor = inst.getNode(hold.anchorBone);
        Node socket = inst.getNode(hold.socketBone);
        Vector3 shoulder = anchor.globalTransform.getTranslation(new Vector3());
        Vector3 gripLow = new Vector3(shoulder).add(hold.gripOffset);
        // cano e empunhadura da pega: baixa (blend 0) ou no ombro (blend 1), com recuo por cima
        Vector3 barrelModel = new Vector3(hold.barrelDirModel).nor();
        Vector3 grip = new Vector3(gripLow);
        if (runBlend > 0f) {
            // corrida: cano para cima e a empunhadura na cintura, à frente do corpo
            barrelModel.lerp(UP_MODEL, runBlend).nor();
            grip.lerp(new Vector3(shoulder).add(RUN_GRIP_OFFSET), runBlend);
        }
        if (aimBlend > 0f) {
            Vector3 dAim = aimDirModel;
            barrelModel.scl(1f - aimBlend).mulAdd(dAim, aimBlend).nor();
            // coronha encostada no ombro: a ponta da coronha fica no ombro, um pouco para trás e para cima
            Matrix4 atOrigin = hold.weaponFrameFor(new Vector3(), barrelModel, new Matrix4());
            Vector3 stockLocalModel = new Vector3(HoldPose.STOCK_SOCKET_LOCAL).mul(atOrigin);
            // coronha no ombro: sobe até a altura da face e entra um pouco para o centro do corpo (encaixe)
            Vector3 stockTarget = new Vector3(shoulder).add(SHOULDER_STOCK_IN_M, SHOULDER_STOCK_UP_M, 0f).mulAdd(barrelModel, -SHOULDER_STOCK_BACK_M);
            Vector3 gripAim = new Vector3(stockTarget).sub(stockLocalModel);
            grip.lerp(gripAim, aimBlend);
        }
        if (recoilBackM > 0f) grip.mulAdd(barrelModel, -recoilBackM);
        if (recoilPitchDeg != 0f) barrelModel.rotate(new Vector3(barrelModel).crs(Vector3.Y).nor(), recoilPitchDeg).nor();
        Matrix4 weapon = hold.weaponFrameFor(grip, barrelModel, new Matrix4());          // arma no modelo
        // mão direita: a arma está presa ao socket, então a mão = arma * inversa(socket na mão)
        Matrix4 rightHand = new Matrix4(weapon).mul(new Matrix4(socket.localTransform).inv());
        Vector3 rightPole = new Vector3(RIGHT_POLE).scl(1f - aimBlend).mulAdd(RIGHT_POLE_AIM, aimBlend);
        solveArm("Right", rightHand.getTranslation(new Vector3()), rightPole,
                rightHand.getRotation(new Quaternion()), null, null);
        // mão esquerda: segura a empunhadura dianteira, com os dedos ao longo do cano
        // guarda dianteira: a foreGripDistM da pega baixa; na postura de ombro, mais perto (o braço esquerdo alcança)
        float foreDist = hold.foreGripDistM + (AIM_FOREGRIP_M - hold.foreGripDistM) * aimBlend;
        Vector3 foreGrip = new Vector3(grip).mulAdd(barrelModel, foreDist);
        Vector3 barrel = new Vector3(hold.barrelLocal).rot(weapon).nor();
        Vector3 weaponUp = new Vector3(hold.upLocal).rot(weapon).nor();
        // mão esquerda sob o guarda-mão: dedos (eixo Y do osso) para o topo da arma, punho abaixo da dianteira,
        // para que a palma (~0,095 m do punho) fique sobre o guarda-mão e os dedos o envolvam
        Vector3 dedos = new Vector3(weaponUp).scl(-1f);   // dedos apontam para cima, a partir de baixo da arma
        Vector3 punhoEsq = new Vector3(foreGrip).mulAdd(dedos, -0.095f);
        solveArm("Left", punhoEsq, LEFT_POLE, null, dedos, new Vector3(barrel).scl(-1f));
        applyFingers(hold);
        inst.calculateTransforms();
    }

    /**
     * Pernas: coxas para trás no salto e flexão ao agachar, como rotações locais sobre o osso. O clipe reescreve os
     * ossos a cada quadro, então isto não acumula entre quadros.
     */
    private void applyLegs() {
        if (legBackBlend <= 0f && crouchBlend <= 0f) return;
        for (String side : new String[]{"Left", "Right"}) {
            Node thigh = inst.getNode(side + "UpLeg");
            Node shin = inst.getNode(side + "Leg");
            if (thigh == null || shin == null) continue;
            float thighDeg = -LEG_BACK_DEG * legBackBlend + CROUCH_THIGH_DEG * crouchBlend;
            float shinDeg = CROUCH_SHIN_DEG * crouchBlend;
            thigh.rotation.mul(new Quaternion(Vector3.X, thighDeg));
            thigh.localTransform.set(thigh.translation, thigh.rotation, thigh.scale);   // a matriz local é a que vale
            shin.rotation.mul(new Quaternion(Vector3.X, shinDeg));
            shin.localTransform.set(shin.translation, shin.rotation, shin.scale);
        }
        inst.calculateTransforms();
    }

    /**
     * Resolve um braço (ombro, cotovelo, punho) até o punho chegar a {@code target}, ou o mais perto possível.
     * Se {@code handRot} não for nulo, a mão recebe essa orientação; senão, o eixo da mão (dedos) aponta para
     * {@code fingerDir}.
     */
    private void solveArm(String side, Vector3 target, Vector3 pole, Quaternion handRot, Vector3 fingerDir,
                          Vector3 handUp) {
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
        // torção do braço superior: fixada pelo polo, para não herdar a torção do clipe ao trocar de animação
        alignRoll(upper, new Vector3(elbow).sub(shoulder), pole);
        inst.calculateTransforms();

        // 2) antebraço: gira para o punho ir até 'reach' (o cotovelo já está em 'elbow')
        Vector3 e1 = fore.globalTransform.getTranslation(new Vector3());
        Vector3 h1 = hand.globalTransform.getTranslation(new Vector3());
        Quaternion dF = rotationBetween(
                new Vector3(h1).sub(e1).nor(), new Vector3(reach).sub(e1).nor());
        setGlobalRotation(fore, new Quaternion(dF).mul(fore.globalTransform.getRotation(new Quaternion())));
        inst.calculateTransforms();
        // torção do antebraço: mesma referência do polo
        alignRoll(fore, new Vector3(reach).sub(elbow), pole);
        inst.calculateTransforms();

        // 3) mão
        if (handRot != null) {
            setGlobalRotation(hand, handRot);
        } else if (fingerDir != null) {
            Vector3 fingersNow = new Vector3(0f, 1f, 0f).rot(hand.globalTransform).nor();
            Quaternion dH = rotationBetween(fingersNow, fingerDir);
            setGlobalRotation(hand, new Quaternion(dH).mul(hand.globalTransform.getRotation(new Quaternion())));
            if (handUp != null) {
                inst.calculateTransforms();   // alignRoll lê a orientação global: precisa estar atualizada
                alignRoll(hand, fingerDir, handUp);   // torção da mão pela arma
            }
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

    /**
     * Diagnóstico: grava as matrizes globais (modelo, 16 valores em ordem de coluna) de todos os ossos no arquivo.
     * Usado para medir deformação de malha fora do libGDX, aplicando a skinning com os pesos reais do GLB.
     */
    public void dumpGlobals(java.io.File file) throws java.io.IOException {
        StringBuilder sb = new StringBuilder("{\n");
        for (int i = 0; i < n; i++) {
            Node node = nodes.get(i);
            if (i > 0) sb.append(",\n");
            sb.append('"').append(node.id).append("\": [");
            float[] v = node.globalTransform.val;
            for (int k = 0; k < 16; k++) {
                if (k > 0) sb.append(',');
                sb.append(v[k]);
            }
            sb.append(']');
        }
        sb.append("\n}\n");
        java.nio.file.Files.write(file.toPath(), sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /** Última medida do IK (valores válidos depois de um quadro com pega). */
    public HoldReport holdReport() { return report; }

    /**
     * Fixa a torção do osso em torno da sua própria direção: o eixo X local fica apontando para o lado do polo
     * (componente do polo perpendicular à direção do osso). Sem isso, a torção do osso segue o clipe, e ao trocar de
     * animação a torção salta de uma vez.
     */
    private static void alignRoll(Node node, Vector3 boneDir, Vector3 pole) {
        Vector3 dir = new Vector3(boneDir).nor();
        Quaternion gq = node.globalTransform.getRotation(new Quaternion());
        Vector3 xNow = new Vector3(1f, 0f, 0f).mul(gq);
        Vector3 xProj = new Vector3(xNow).mulAdd(dir, -xNow.dot(dir));
        Vector3 refProj = new Vector3(pole).mulAdd(dir, -pole.dot(dir));
        if (xProj.len2() < 1e-8f || refProj.len2() < 1e-8f) return;   // sem referência estável: mantém
        xProj.nor();
        refProj.nor();
        float angle = (float) Math.atan2(new Vector3(xProj).crs(refProj).dot(dir), xProj.dot(refProj));
        Quaternion twist = new Quaternion(dir, (float) Math.toDegrees(angle));
        setGlobalRotation(node, new Quaternion(twist).mul(gq));
    }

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

    /**
     * Lê a pose atualmente aplicada de cada nó. Usa a matriz local (não a TRS): o AnimationController grava o clipe
     * na matriz local dos ossos animados, e a TRS desses nós pode estar desatualizada.
     */
    private void copyNodesTo(Vector3[] t, Quaternion[] r, Vector3[] s) {
        for (int i = 0; i < n; i++) {
            decompose(nodes.get(i), t[i], r[i], s[i]);
        }
    }

    /**
     * Pose de um nó a partir da matriz local: translação e rotação (normalizadas). A escala vem do próprio nó, não da
     * matriz: nenhum clipe aprovado anima escala, e a matriz do controlador pode trazer escala espúria (não uniforme)
     * de quaternions não normalizados na interpolação.
     */
    private static void decompose(Node node, Vector3 t, Quaternion r, Vector3 s) {
        node.localTransform.getTranslation(t);
        node.localTransform.getRotation(r, true);
        r.nor();   // matriz levemente não ortonormal dá quaternion de norma != 1: escala espúria ao remontar a matriz
        s.set(node.scale);
    }

    private static void copyFrom(Vector3[] t0, Quaternion[] r0, Vector3[] s0, Vector3[] t, Quaternion[] r, Vector3[] s) {
        for (int i = 0; i < t0.length; i++) {
            t[i].set(t0[i]);
            r[i].set(r0[i]);
            s[i].set(s0[i]);
        }
    }

    /**
     * Grava a pose (translação, rotação, escala) nos nós e sincroniza a matriz local em cache. Sem essa sincronia, um
     * osso animado (o AnimationController marca o nó como animado) ignoraria esta pose e usaria a do clipe: a mistura
     * de transição não teria efeito nesses ossos e a pose saltaria ao trocar de clipe.
     */
    private void writeNodes(Vector3[] t, Quaternion[] r, Vector3[] s) {
        for (int i = 0; i < n; i++) {
            Node node = nodes.get(i);
            node.translation.set(t[i]);
            node.rotation.set(r[i]);
            node.scale.set(s[i]);
            node.localTransform.set(node.translation, node.rotation, node.scale);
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
        if (lying) inst.transform.rotate(Vector3.X, 90f);     // de bruços: a frente (+Z) aponta para o chão
    }

    /** Deitado: o corpo fica de bruços, com a cabeça para a frente, sem animação de rastejar (não há clipe). */
    public void setLying(boolean on) {
        this.lying = on;
    }

    public boolean isLying() {
        return lying;
    }

    /** Ponto mais à frente do esqueleto (Z do modelo): é o que toca o chão quando o corpo está de bruços. */
    private float frontmostZ() {
        float maxZ = -Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            float z = nodes.get(i).globalTransform.getTranslation(tmpZ).z;
            if (z > maxZ) maxZ = z;
        }
        return maxZ;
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
