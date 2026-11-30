package com.semlimites.weapons;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HoldPoseTest {
    private static final Vector3 GRIP = new Vector3(-0.16f, 1.28f, 0.08f);

    @Test
    void canoAponta_paraADirecaoDoModelo() {
        HoldPose pose = HoldPose.rifleLowReady();
        Matrix4 frame = pose.weaponFrame(GRIP, new Matrix4());
        Vector3 barrelInModel = new Vector3(pose.barrelLocal).rot(frame).nor();
        assertEquals(1f, barrelInModel.dot(pose.barrelDirModel.cpy().nor()), 1e-4f,
                "o eixo do cano no modelo deve coincidir com a direção pedida");
    }

    @Test
    void origemDaArmaEstaNaEmpunhadura() {
        Matrix4 frame = HoldPose.rifleLowReady().weaponFrame(GRIP, new Matrix4());
        assertEquals(0f, frame.getTranslation(new Vector3()).dst(GRIP), 1e-6f);
    }

    @Test
    void pontoDaMaoEsquerdaFicaSobreOCano() {
        HoldPose pose = HoldPose.rifleLowReady();
        Matrix4 frame = pose.weaponFrame(GRIP, new Matrix4());
        Vector3 fore = pose.foreGripLocal(new Vector3()).mul(frame);
        Vector3 offset = new Vector3(fore).sub(GRIP).nor();
        assertEquals(1f, offset.dot(pose.barrelDirModel.cpy().nor()), 1e-4f,
                "a empunhadura dianteira fica à frente da mão direita, na direção do cano");
        assertEquals(pose.foreGripDistM, fore.dst(GRIP), 1e-4f);
    }

    @Test
    void rotacaoEhPropria_eTopoFicaParaCima() {
        HoldPose pose = HoldPose.rifleLowReady();
        Matrix4 frame = pose.weaponFrame(GRIP, new Matrix4());
        Vector3 up = new Vector3(pose.upLocal).rot(frame).nor();
        assertTrue(up.y > 0.5f, "o topo da arma deve ficar para cima, não de cabeça para baixo");
        float det = frame.det3x3();
        assertEquals(1f, det, 1e-4f, "rotação própria (sem espelhamento)");
    }

    @Test
    void eixosDoSocketSaoOrtogonais() {
        HoldPose pose = HoldPose.rifleLowReady();
        assertEquals(1f, pose.barrelLocal.len(), 1e-4f);
        assertEquals(1f, pose.upLocal.len(), 1e-4f);
        assertEquals(0f, pose.barrelLocal.dot(pose.upLocal), 1e-4f);
    }

    @Test
    void distanciaDaMaoEsquerdaPrecisaSerPositiva() {
        boolean lancou = false;
        try {
            new HoldPose("X", "WeaponR", "Spine2", new Vector3(), new Vector3(0, 0, 1),
                    new Vector3(1, 0, 0), new Vector3(0, 1, 0), 0f,
                    new float[5], new float[5]);
        } catch (IllegalArgumentException e) {
            lancou = true;
        }
        assertTrue(lancou);
    }
}
