package com.semlimites.camera;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AimZoomTest {
    @Test
    void mirarFechaOCampoSemUltrapassarEVoltaAoNormal() {
        AimZoom z = new AimZoom();
        float prev = z.fovDeg();
        for (int i = 0; i < 300; i++) {
            z.update(1f / 60f, true);
            assertTrue(z.fovDeg() <= prev + 1e-4f, "fecha sempre");
            assertTrue(z.fovDeg() >= AimZoom.FOV_AIM_DEG - 1e-3f, "não passa do alvo");
            prev = z.fovDeg();
        }
        assertEquals(AimZoom.FOV_AIM_DEG, z.fovDeg(), 0.05f);
        for (int i = 0; i < 300; i++) z.update(1f / 60f, false);
        assertEquals(AimZoom.FOV_NORMAL_DEG, z.fovDeg(), 0.05f);
    }
}
