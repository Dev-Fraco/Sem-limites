package com.semlimites.mira;

import com.badlogic.gdx.math.Vector3;
import com.semlimites.world.Colliders;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AimCoordinatorTest {
    private static final Vector3 ORIGEM = new Vector3(0f, 1.5f, 0f);
    private static final Vector3 TORSO = new Vector3(0f, 1.25f, 10f);   // alvo à frente, na linha da mira (yaw 0)
    private static final float DT = 1f / 60f;

    @Test
    void controleTotalNaoAssisteEMantemOArrasto() {
        AimCoordinator a = new AimCoordinator();
        AimCoordinator.Result r = a.update(DT, AimCoordinator.Mode.CONTROLE_TOTAL, false, 0f, 0f, 2f, 0f,
                true, true, TORSO, true, new Colliders(), ORIGEM, 150f, 1f);
        assertFalse(r.assisted);
        assertEquals(2f, r.yawDeg, 1e-4f, "a mira é só o que o jogador arrastou");
    }

    @Test
    void precisoAoMirarComMiraOpticaDesligaAAssistencia() {
        AimCoordinator a = new AimCoordinator();
        AimCoordinator.Result r = a.update(DT, AimCoordinator.Mode.PRECISO_AO_MIRAR, true, 0f, 0f, 1.5f, 0f,
                true, true, TORSO, true, new Colliders(), ORIGEM, 150f, 2f);
        assertFalse(r.assisted, "com mira óptica aberta, o controle é manual");
        assertEquals(1.5f, r.yawDeg, 1e-4f);
    }

    @Test
    void precisoAoMirarSemOpticaAssiste() {
        AimCoordinator a = new AimCoordinator();
        AimCoordinator.Result r = a.update(DT, AimCoordinator.Mode.PRECISO_AO_MIRAR, false, 0f, 0f, 1.5f, 0f,
                true, true, TORSO, true, new Colliders(), ORIGEM, 150f, 1f);
        assertTrue(r.assisted, "sem mira óptica, o comportamento é o padrão");
    }

    @Test
    void padraoPuxaAMiraParaOTorsoAoApertarOTiro() {
        AimCoordinator a = new AimCoordinator();
        float erroInicial = 2f;                              // a mira está 2° à direita do alvo
        AimCoordinator.Result r = a.update(DT, AimCoordinator.Mode.PADRAO, false, 0f, 0f, erroInicial, 0f,
                true, true, TORSO, true, new Colliders(), ORIGEM, 150f, 1f);
        assertTrue(r.assisted, "o aperto do tiro trava o alvo");
        assertTrue(Math.abs(r.yawDeg) < Math.abs(erroInicial), "a mira vai para o torso: " + r.yawDeg);
    }

    @Test
    void semAlvoAValidoNaoAssiste() {
        AimCoordinator a = new AimCoordinator();
        AimCoordinator.Result r = a.update(DT, AimCoordinator.Mode.PADRAO, false, 0f, 0f, 2f, 0f,
                true, true, TORSO, false, new Colliders(), ORIGEM, 150f, 1f);   // alvo morto
        assertFalse(r.assisted);
    }

    @Test
    void paredeNoCaminhoImpedeAAssistencia() {
        Colliders c = new Colliders();
        c.addBox(0f, 1.3f, 5f, 4f, 2f, 0.4f);
        AimCoordinator a = new AimCoordinator();
        AimCoordinator.Result r = a.update(DT, AimCoordinator.Mode.PADRAO, false, 0f, 0f, 2f, 0f,
                true, true, TORSO, true, c, ORIGEM, 150f, 1f);
        assertFalse(r.assisted, "não adquire alvo atrás de parede");
    }

    @Test
    void semTiroNaoHaCorrecaoResidual() {
        AimCoordinator a = new AimCoordinator();
        a.update(DT, AimCoordinator.Mode.PADRAO, false, 0f, 0f, 2f, 0f, true, true, TORSO, true, new Colliders(), ORIGEM, 150f, 1f);
        AimCoordinator.Result solto = a.update(DT, AimCoordinator.Mode.PADRAO, false, 0f, 0f, 0f, 0f,
                false, false, TORSO, true, new Colliders(), ORIGEM, 150f, 1f);
        assertFalse(solto.assisted, "soltou o tiro: nenhuma correção fica");
        assertEquals(0f, solto.yawDeg, 1e-4f);
    }
}
