package com.semlimites.camera;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CameraMathTest {
    @Test
    void forwardInputKeepsCameraHeading() {
        assertEquals(0.0f, CameraMath.movementYawDegrees(0.0f, 0.0f, 1.0f), 0.001f);
    }

    @Test
    void rightInputTurnsBodyRightInsteadOfStrafing() {
        assertEquals(90.0f, CameraMath.movementYawDegrees(0.0f, 1.0f, 0.0f), 0.001f);
    }

    @Test
    void leftInputTurnsBodyLeftInsteadOfStrafing() {
        assertEquals(-90.0f, CameraMath.movementYawDegrees(0.0f, -1.0f, 0.0f), 0.001f);
    }

    @Test
    void backwardInputCanBecomeTurnAroundAndForwardWalk() {
        assertEquals(180.0f, Math.abs(CameraMath.movementYawDegrees(0.0f, 0.0f, -1.0f)), 0.001f);
    }

    @Test
    void movementDirectionIsRelativeToCameraYaw() {
        assertEquals(90.0f, CameraMath.movementYawDegrees(90.0f, 0.0f, 1.0f), 0.001f);
    }

    @Test
    void wrapsAnglesIntoMinus180ToPlus180() {
        assertEquals(-170.0f, CameraMath.wrapDegrees(190.0f), 0.001f);
        assertEquals(170.0f, CameraMath.wrapDegrees(-190.0f), 0.001f);
    }
}
