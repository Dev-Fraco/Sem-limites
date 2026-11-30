package com.semlimites.camera;

/**
 * All camera values in one place. Distances/heights are world units (the SEM LIMITES
 * character is approximately 1.92 m tall, so the defaults assume 1 world unit = 1 m).
 *
 * The geometry values are an original starting calibration based on public third-person
 * calibration values for the SEM LIMITES character and target devices.
 */
public class CameraTuning {
    // Shoulder framing: positive side offset places the camera to the character's right.
    public float shoulderOffset = 0.42f;
    public float aimShoulderOffset = 0.24f;
    public float targetHeight = 2.80f;      // pivô a 2,80 m do chão (pedido: o mesmo ao atirar)
    public float aimTargetHeight = 2.80f;

    // Distance from the character pivot to camera.
    public float followDistance = 2.20f;    // câmera mais perto do personagem (antes 3,55)
    public float aimDistance = 1.80f;
    public float scope2xDistance = 1.67f;
    public float scope4xDistance = 1.58f;
    public float sniperDistance = 1.52f;
    public float minimumDistance = 0.48f;

    // Pitch convention: negative = look upward; positive = look downward.
    public float initialPitchDegrees = 8.0f;
    public float minimumPitchDegrees = -32.0f;
    public float maximumPitchDegrees = 48.0f;

    // Touch response. Sensitivity sliders are represented on a 0..200 scale.
    // Sensitivity scale is an original SEM LIMITES tuning range.
    public float horizontalDegreesPerPixel = 0.28f;
    public float verticalDegreesPerPixel = 0.22f;
    public float horizontalSensitivity = 100.0f;
    public float verticalSensitivity = 100.0f;
    public float generalSensitivity = 100.0f;
    public float redDotSensitivity = 90.0f;
    public float scope2xSensitivity = 80.0f;
    public float scope4xSensitivity = 70.0f;
    public float sniperSensitivity = 45.0f;
    public float freeLookSensitivity = 80.0f;

    // Smoothing (larger = more responsive). Exponential smoothing is frame-rate independent.
    public float rotationSharpness = 20.0f;
    public float followSharpness = 15.0f;
    public float profileSharpness = 12.0f;
    public float collisionRecoverySharpness = 5.0f;

    // Perspective and subtle movement feedback.
    public float normalFieldOfView = 67.0f;
    public float sprintFieldOfView = 70.0f;
    public float redDotFieldOfView = 58.0f;
    public float scope2xFieldOfView = 47.0f;
    public float scope4xFieldOfView = 36.0f;
    public float sniperFieldOfView = 29.0f;
    public float walkBobAmplitude = 0.012f;
    public float sprintBobAmplitude = 0.022f;
    public float walkBobFrequency = 8.5f;
    public float sprintBobFrequency = 11.0f;

    // Collision. 0.25 m matches the margin documented by the current SEM LIMITES README.
    public float collisionPadding = 0.25f;
    public float cameraCollisionRadius = 0.16f;
    public float recoilRecoverySharpness = 13.0f;

    /** Returns the sensitivity slider associated with the selected profile. */
    public float getSensitivity(CameraAimProfile profile) {
        if (profile == null) return generalSensitivity;
        switch (profile) {
            case RED_DOT: return redDotSensitivity;
            case SCOPE_2X: return scope2xSensitivity;
            case SCOPE_4X: return scope4xSensitivity;
            case SNIPER: return sniperSensitivity;
            case FREE_LOOK: return freeLookSensitivity;
            case GENERAL:
            default: return generalSensitivity;
        }
    }

    public float getDistance(CameraAimProfile profile) {
        if (profile == null) return followDistance;
        switch (profile) {
            case RED_DOT: return aimDistance;
            case SCOPE_2X: return scope2xDistance;
            case SCOPE_4X: return scope4xDistance;
            case SNIPER: return sniperDistance;
            case GENERAL:
            case FREE_LOOK:
            default: return followDistance;
        }
    }

    public float getShoulderOffset(CameraAimProfile profile) {
        if (profile == null) return shoulderOffset;
        switch (profile) {
            case RED_DOT: return aimShoulderOffset;
            case SCOPE_2X: return aimShoulderOffset * 0.78f;
            case SCOPE_4X: return aimShoulderOffset * 0.58f;
            case SNIPER: return aimShoulderOffset * 0.42f;
            case GENERAL:
            case FREE_LOOK:
            default: return shoulderOffset;
        }
    }

    public float getTargetHeight(CameraAimProfile profile) {
        if (profile == null) return targetHeight;
        switch (profile) {
            case RED_DOT:
            case SCOPE_2X:
            case SCOPE_4X:
            case SNIPER: return aimTargetHeight;
            case GENERAL:
            case FREE_LOOK:
            default: return targetHeight;
        }
    }

    public float getFieldOfView(CameraAimProfile profile, boolean sprinting) {
        if (profile == null) return sprinting ? sprintFieldOfView : normalFieldOfView;
        switch (profile) {
            case RED_DOT: return redDotFieldOfView;
            case SCOPE_2X: return scope2xFieldOfView;
            case SCOPE_4X: return scope4xFieldOfView;
            case SNIPER: return sniperFieldOfView;
            case GENERAL:
            case FREE_LOOK:
            default: return sprinting ? sprintFieldOfView : normalFieldOfView;
        }
    }
}
