package com.semlimites.weapons;

import com.badlogic.gdx.math.Matrix3;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;

/**
 * Pega de uma arma no personagem: onde fica a empunhadura, para onde aponta o cano e onde está a mão esquerda.
 *
 * Os dados são de cada modelo de arma e ficam fora da lógica do IK. Trocar de arma é trocar a instância deste
 * objeto (por exemplo, uma submetralhadora com outro cano e outro ponto de apoio), sem reescrever o sistema.
 *
 * Referenciais:
 * - {@code socket}: osso onde a arma está presa (no rig, "WeaponR"). A arma é rígida neste osso.
 * - {@code barrelLocal} e {@code upLocal}: eixo do cano e "para cima" da arma, no referencial do socket.
 * - {@code anchor}: osso de referência do tronco (no rig, "Spine2"); a pega é descrita em relação a ele.
 * - modelo: referencial do personagem (pés na origem, frente em +Z, cima em +Y).
 */
public final class HoldPose {
    public final String name;
    public final String socketBone;
    public final String anchorBone;
    /** Empunhadura da mão direita, em relação ao osso âncora, no referencial do modelo. */
    public final Vector3 gripOffset;
    /** Direção do cano no modelo (será normalizada). */
    public final Vector3 barrelDirModel;
    /** Eixo do cano no socket (unitário). */
    public final Vector3 barrelLocal;
    /** "Para cima" da arma no socket (unitário, perpendicular ao cano). */
    public final Vector3 upLocal;
    /** Distância, ao longo do cano, da empunhadura até o ponto onde a mão esquerda segura a arma. */
    public final float foreGripDistM;
    /**
     * Curvatura de cada dedo na pegada, em graus, na ordem polegar, indicador, médio, anelar, mindinho.
     * Mão direita: indicador curvado no gatilho, os outros dedos envolvendo a empunhadura.
     */
    public final float[] rightCurlDeg;
    /** Curvatura da mão esquerda, em torno do guarda-mão. Mesma ordem de {@link #rightCurlDeg}. */
    public final float[] leftCurlDeg;

    public HoldPose(String name, String socketBone, String anchorBone, Vector3 gripOffset, Vector3 barrelDirModel,
                    Vector3 barrelLocal, Vector3 upLocal, float foreGripDistM,
                    float[] rightCurlDeg, float[] leftCurlDeg) {
        if (foreGripDistM <= 0f) throw new IllegalArgumentException("distância da mão esquerda deve ser positiva");
        if (rightCurlDeg.length != 5 || leftCurlDeg.length != 5) {
            throw new IllegalArgumentException("curvatura deve ter 5 valores: polegar, indicador, médio, anelar, mindinho");
        }
        this.rightCurlDeg = rightCurlDeg.clone();
        this.leftCurlDeg = leftCurlDeg.clone();
        this.name = name;
        this.socketBone = socketBone;
        this.anchorBone = anchorBone;
        this.gripOffset = new Vector3(gripOffset);
        this.barrelDirModel = new Vector3(barrelDirModel).nor();
        this.barrelLocal = new Vector3(barrelLocal).nor();
        // "para cima" sempre perpendicular ao cano (o cano define a direção; o topo só fixa o rolamento)
        this.upLocal = new Vector3(upLocal).mulAdd(this.barrelLocal, -upLocal.dot(this.barrelLocal)).nor();
        this.foreGripDistM = foreGripDistM;
    }

    /** Rifle de assalto de treino em low ready. Dados medidos do modelo medium_1024.glb (ver docs/integracao). */
    public static HoldPose rifleLowReady() {
        return new HoldPose(
                "RIFLE_LOW_READY",
                "WeaponR",
                // ancorado ao ombro direito (osso RightArm): no salto o tronco desce ~25 cm, e uma pega presa ao
                // tronco fica perto demais do ombro (abaixo do limite de dobra). Presa ao ombro, a distância é fixa.
                "RightArm",
                // empunhadura ~(-0.14, 1.34, 0.17): na frente do peito, à direita. Offset em relação ao ombro.
                // Cano a ~46 graus para baixo: o máximo com as mãos e o cano fora do tronco e os cotovelos naturais
                // (ver docs/integracao/pega-fuzil.md, seção 1.3). Mais baixo exige o braço esquerdo além do alcance.
                new Vector3(0.069f, -0.203f, 0.151f),
                new Vector3(0.69f, -0.72f, 0.10f),       // cano cruza à frente do peito, inclinado ~46° para baixo
                new Vector3(-0.089f, 0.764f, 0.639f),    // eixo do cano: sentido da ponta (oposto ao eixo PCA medido,
                                                         // que vai do punho para a coronha)
                new Vector3(0.049f, 0.644f, -0.763f),    // segundo eixo principal: lado de cima da arma
                0.25f,
                new float[]{20f, 45f, 120f, 120f, 120f},    // direita: indicador no gatilho, demais envolvem a empunhadura
                new float[]{90f, 90f, 95f, 95f, 90f});   // esquerda: envolve o guarda-mão (polegar a 90°: ponta na arma)
    }

    /**
     * Coronha do fuzil no referencial do socket {@code WeaponR} (origem = empunhadura). Medido na malha do modelo
     * (vértices do material Gunmetal/Polymer, em coordenadas locais do osso): é a ponta da coronha, no eixo do cano.
     */
    public static final Vector3 STOCK_SOCKET_LOCAL = new Vector3(0.055f, -0.185f, -0.278f);
    /**
     * Socket virtual "Muzzle": ponta do cano, no referencial do socket {@code WeaponR}. Medido na malha: o vértice
     * mais à frente no eixo do cano (a ponta é de onde saem o clarão, o traçador e a bala).
     */
    public static final Vector3 MUZZLE_SOCKET_LOCAL = new Vector3(-0.049f, 0.478f, 0.334f);

    /** Ponto da mão esquerda (empunhadura dianteira), no referencial do socket. */
    public Vector3 foreGripLocal(Vector3 out) {
        return out.set(barrelLocal).scl(foreGripDistM);
    }

    /**
     * Transformação da arma no modelo: origem na empunhadura, eixo do cano apontando para {@code barrelDirModel},
     * "para cima" o mais próximo possível do topo do mundo. Usa a base (cano, cima, lado) nos dois referenciais.
     */
    public Matrix4 weaponFrame(Vector3 grip, Matrix4 out) {
        return weaponFrameFor(grip, barrelDirModel, out);
    }

    /**
     * Como {@link #weaponFrame}, mas com a direção do cano dada (no modelo). Usado pela postura de ombro, em que o cano
     * segue a mira. Não altera a pega baixa: {@code weaponFrame} chama esta função com {@link #barrelDirModel}.
     */
    public Matrix4 weaponFrameFor(Vector3 grip, Vector3 barrelDir, Matrix4 out) {
        Vector3 m = new Vector3(barrelDir).nor();
        Vector3 upM = new Vector3(0f, 1f, 0f).mulAdd(m, -m.y).nor();   // "cima" do mundo, perpendicular ao cano
        if (upM.len2() < 1e-10f) upM.set(0f, 0f, 1f);                  // cano na vertical: referência secundária
        Vector3 sideM = new Vector3(m).crs(upM).nor();

        Vector3 b = new Vector3(barrelLocal);
        Vector3 u = new Vector3(upLocal);
        Vector3 s = new Vector3(b).crs(u).nor();

        // R = [m upM sideM] * [b u s]^T (bases ortonormais, então a inversa é a transposta)
        Matrix3 mm = new Matrix3(new float[]{m.x, m.y, m.z, upM.x, upM.y, upM.z, sideM.x, sideM.y, sideM.z});
        Matrix3 ml = new Matrix3(new float[]{b.x, b.y, b.z, u.x, u.y, u.z, s.x, s.y, s.z});
        Matrix3 r = mm.mul(ml.transpose());
        Matrix4 rot = new Matrix4(new float[]{
                r.val[0], r.val[1], r.val[2], 0f,
                r.val[3], r.val[4], r.val[5], 0f,
                r.val[6], r.val[7], r.val[8], 0f,
                0f, 0f, 0f, 1f});
        Quaternion q = rot.getRotation(new Quaternion());
        return out.idt().translate(grip).rotate(q);
    }
}
