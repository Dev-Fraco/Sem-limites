package com.semlimites.anim;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Contrato entre o rig exportado pelo Ara e o que o jogo usa (lido do rig.json real, sem GL). */
class CharacterRigContractTest {
    private static final File RIG = new File("../assets/characters/sem-limites-operador/SemLimites_Operador.rig.json");

    private static Set<String> bones() {
        JsonValue root = new JsonReader().parse(new FileHandle(RIG));
        Set<String> names = new HashSet<>();
        for (JsonValue b = root.get("bones").child; b != null; b = b.next) {
            names.add(b.getString("name"));
        }
        return names;
    }

    @Test
    void ossosHumanoidesEArmaSaoEncontrados() {
        Set<String> names = bones();
        String[] required = {
            "Hips", "Spine", "Spine1", "Spine2", "Neck", "Head",
            "LeftShoulder", "LeftArm", "LeftForeArm", "LeftHand",
            "RightShoulder", "RightArm", "RightForeArm", "RightHand",
            "LeftUpLeg", "LeftLeg", "LeftFoot", "RightUpLeg", "RightLeg", "RightFoot",
            "WeaponR"
        };
        for (String n : required) assertTrue(names.contains(n), "osso ausente: " + n);
    }

    @Test
    void temCincoDedosPorMao() {
        Set<String> names = bones();
        for (String side : new String[]{"Left", "Right"}) {
            int count = 0;
            for (String finger : new String[]{"Thumb", "Index", "Middle", "Ring", "Pinky"}) {
                for (int i = 1; i <= 4; i++) {
                    if (names.contains(side + "Hand" + finger + i)) count++;
                }
            }
            assertEquals(20, count, side + " hand: 5 dedos x 4 ossos (incluindo a ponta)");
        }
    }

    @Test
    void rigTemSessentaESeisOssosComoExportado() {
        assertEquals(66, bones().size());
    }
}
