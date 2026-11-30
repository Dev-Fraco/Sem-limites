package com.semlimites.camera;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * Mobile third-person shoulder camera for SEM LIMITES (libGDX 1.13.1 / Java).
 *
 * Design goals:
 * - Camera rotates independently while the character is idle.
 * - Advancing moves in camera-forward direction; the caller turns the character toward
 *   the requested movement direction only while there is movement input.
 * - Right-shoulder framing keeps the avatar slightly left of screen centre.
 * - Aim profiles smoothly change shoulder offset, distance and FOV.
 * - Collision is delegated to the game's real physics/world query.
 *
 * Call update() once per render frame after reading player state and before rendering.
 */
public final class ThirdPersonCameraController {
    private final PerspectiveCamera camera;
    private final CameraTuning tuning;
    private final CameraCollisionResolver collisionResolver;

    private final Vector3 pivotTarget = new Vector3();
    private final Vector3 pivotCurrent = new Vector3();
    private final Vector3 viewDirection = new Vector3();
    private final Vector3 cameraRight = new Vector3();
    private final Vector3 desiredCameraPosition = new Vector3();
    private final Vector3 armVector = new Vector3();
    private final Vector3 movementForward = new Vector3();
    private final Vector3 movementRight = new Vector3();
    private final Vector3 movementScratch = new Vector3();

    private CameraAimProfile aimProfile = CameraAimProfile.GENERAL;
    private float targetYawDegrees;
    private float currentYawDegrees;
    private float targetPitchDegrees;
    private float currentPitchDegrees;
    private float shoulderSide = 1.0f;
    private float currentArmLength = -1.0f;
    private float currentFov = -1.0f;
    private float recoilPitchDegrees;
    private float recoilYawDegrees;
    private float bobTime;
    private boolean initialized;
    private boolean cameraEnabled = true;

    public ThirdPersonCameraController(PerspectiveCamera camera, CameraTuning tuning,
                                       CameraCollisionResolver collisionResolver) {
        if (camera == null) throw new IllegalArgumentException("camera cannot be null");
        this.camera = camera;
        this.tuning = tuning == null ? new CameraTuning() : tuning;
        this.collisionResolver = collisionResolver == null
                ? new NoCameraCollisionResolver() : collisionResolver;
        this.targetPitchDegrees = this.tuning.initialPitchDegrees;
        this.currentPitchDegrees = this.targetPitchDegrees;
    }

    /**
     * Update camera. playerPosition is the character's feet/root world position.
     * moveX/moveY must be normalized joystick axes in [-1, 1].
     * Character yaw is in degrees; yaw=0 means the character faces world -Z.
     */
    public void update(float deltaSeconds, Vector3 playerPosition, float playerYawDegrees,
                       float moveX, float moveY, boolean sprinting) {
        if (!cameraEnabled || playerPosition == null) return;
        float dt = MathUtils.clamp(deltaSeconds, 0.0f, 0.05f);
        if (!initialized) {
            targetYawDegrees = playerYawDegrees;
            currentYawDegrees = playerYawDegrees;
            targetPitchDegrees = MathUtils.clamp(tuning.initialPitchDegrees,
                    tuning.minimumPitchDegrees, tuning.maximumPitchDegrees);
            currentPitchDegrees = targetPitchDegrees;
            pivotTarget.set(playerPosition.x, playerPosition.y + tuning.targetHeight, playerPosition.z);
            pivotCurrent.set(pivotTarget);
            initialized = true;
        }

        float pivotHeight = tuning.getTargetHeight(aimProfile);
        pivotTarget.set(playerPosition.x, playerPosition.y + pivotHeight, playerPosition.z);
        float followAlpha = expAlpha(tuning.followSharpness, dt);
        pivotCurrent.lerp(pivotTarget, followAlpha);

        float rotateAlpha = expAlpha(tuning.rotationSharpness, dt);
        float yawWithRecoil = targetYawDegrees + recoilYawDegrees;
        currentYawDegrees = lerpAngleDegrees(currentYawDegrees, yawWithRecoil, rotateAlpha);
        float pitchWithRecoil = MathUtils.clamp(targetPitchDegrees + recoilPitchDegrees,
                tuning.minimumPitchDegrees, tuning.maximumPitchDegrees);
        currentPitchDegrees += (pitchWithRecoil - currentPitchDegrees) * rotateAlpha;

        // Recoil fades independently so multiple shots can stack naturally.
        float recoilAlpha = expAlpha(tuning.recoilRecoverySharpness, dt);
        recoilPitchDegrees += (0.0f - recoilPitchDegrees) * recoilAlpha;
        recoilYawDegrees += (0.0f - recoilYawDegrees) * recoilAlpha;

        boolean moving = Math.abs(moveX) + Math.abs(moveY) > 0.08f;
        if (moving) {
            bobTime += dt * (sprinting ? tuning.sprintBobFrequency : tuning.walkBobFrequency);
        }
        float bob = 0.0f;
        if (moving && aimProfile == CameraAimProfile.GENERAL) {
            bob = MathUtils.sin(bobTime) * (sprinting
                    ? tuning.sprintBobAmplitude : tuning.walkBobAmplitude);
        }

        float wantedDistance = tuning.getDistance(aimProfile);
        if (sprinting && aimProfile == CameraAimProfile.GENERAL) wantedDistance += 0.08f;
        float wantedShoulder = tuning.getShoulderOffset(aimProfile) * shoulderSide;

        float yawRad = currentYawDegrees * MathUtils.degreesToRadians;
        float pitchRad = currentPitchDegrees * MathUtils.degreesToRadians;
        float cosPitch = MathUtils.cos(pitchRad);
        // Camera looks toward -Z at yaw=0. Positive pitch means looking downward.
        viewDirection.set(MathUtils.sin(yawRad) * cosPitch,
                -MathUtils.sin(pitchRad),
                -MathUtils.cos(yawRad) * cosPitch).nor();
        cameraRight.set(viewDirection).crs(Vector3.Y).nor();

        desiredCameraPosition.set(pivotCurrent)
                .mulAdd(viewDirection, -wantedDistance)
                .mulAdd(cameraRight, wantedShoulder);
        desiredCameraPosition.y += bob;

        armVector.set(desiredCameraPosition).sub(pivotCurrent);
        float wantedArmLength = armVector.len();
        float safeArmLength = collisionResolver.resolveSafeArmLength(
                pivotCurrent, desiredCameraPosition, wantedArmLength,
                tuning.collisionPadding, tuning.cameraCollisionRadius);
        safeArmLength = MathUtils.clamp(safeArmLength,
                Math.min(tuning.minimumDistance, wantedArmLength), wantedArmLength);

        // Obstruction pulls the camera in immediately; after the obstruction clears it
        // returns gradually to avoid a visible pop.
        if (currentArmLength < 0.0f) currentArmLength = safeArmLength;
        if (safeArmLength < currentArmLength) {
            currentArmLength = safeArmLength;
        } else {
            currentArmLength += (safeArmLength - currentArmLength)
                    * expAlpha(tuning.collisionRecoverySharpness, dt);
        }

        if (wantedArmLength > 0.0001f) {
            armVector.nor().scl(currentArmLength);
            camera.position.set(pivotCurrent).add(armVector);
        } else {
            camera.position.set(pivotCurrent);
        }

        // ALTERAÇÃO de integração: a câmera olha exatamente na direção de visão (yaw/pitch), sem convergir para um
        // ponto à frente do pivô. Assim o centro da tela coincide com a mira do jogo (o tiro sai da mira).
        camera.up.set(Vector3.Y);
        camera.direction.set(viewDirection);

        float wantedFov = tuning.getFieldOfView(aimProfile, sprinting);
        if (currentFov < 0.0f) currentFov = camera.fieldOfView;
        currentFov += (wantedFov - currentFov) * expAlpha(tuning.profileSharpness, dt);
        camera.fieldOfView = currentFov;
        camera.update();
    }

    /**
     * ADIÇÃO ao pacote (integração): define a orientação da câmera em graus, com a convenção do pacote (yaw 0 = -Z;
     * pitch positivo = olhando para baixo). Usado para aplicar a orientação já corrigida pelo coordenador de mira.
     */
    public void setLook(float yawDegrees, float pitchDegrees) {
        targetYawDegrees = wrapAngleDegrees(yawDegrees);
        targetPitchDegrees = MathUtils.clamp(pitchDegrees, tuning.minimumPitchDegrees, tuning.maximumPitchDegrees);
    }

    /** ADIÇÃO ao pacote (integração): comprimento atual do braço (pivô até a câmera), em metros, depois da colisão. */
    public float getArmLength() {
        return currentArmLength < 0.0f ? 0.0f : currentArmLength;
    }

    /** Add raw touch drag in screen pixels. dx positive = swipe right; dy positive = swipe down. */
    public void addLookDelta(float dxPixels, float dyPixels) {
        float slider = MathUtils.clamp(tuning.getSensitivity(aimProfile), 0.0f, 200.0f) / 100.0f;
        float horizontal = tuning.horizontalDegreesPerPixel * tuning.horizontalSensitivity / 100.0f;
        float vertical = tuning.verticalDegreesPerPixel * tuning.verticalSensitivity / 100.0f;
        targetYawDegrees = wrapAngleDegrees(targetYawDegrees + dxPixels * horizontal * slider);
        targetPitchDegrees = MathUtils.clamp(targetPitchDegrees + dyPixels * vertical * slider,
                tuning.minimumPitchDegrees, tuning.maximumPitchDegrees);
    }

    /** Set sight mode. GENERAL is the normal third-person camera. */
    public void setAimProfile(CameraAimProfile profile) {
        aimProfile = profile == null ? CameraAimProfile.GENERAL : profile;
    }

    public CameraAimProfile getAimProfile() {
        return aimProfile;
    }

    /** Swap to left shoulder (-1) or right shoulder (+1). */
    public void setShoulderSide(float side) {
        shoulderSide = side < 0.0f ? -1.0f : 1.0f;
    }

    public void swapShoulder() {
        shoulderSide *= -1.0f;
    }

    /** Recoil moves the view upward and may add a small horizontal kick. */
    public void addRecoil(float upwardDegrees, float horizontalDegrees) {
        recoilPitchDegrees -= Math.max(0.0f, upwardDegrees);
        recoilYawDegrees += horizontalDegrees;
    }

    public void resetLook(float playerYawDegrees) {
        targetYawDegrees = playerYawDegrees;
        targetPitchDegrees = tuning.initialPitchDegrees;
    }

    public void setCameraEnabled(boolean enabled) {
        cameraEnabled = enabled;
    }

    public boolean isCameraEnabled() {
        return cameraEnabled;
    }

    public float getCameraYawDegrees() {
        return targetYawDegrees;
    }

    public float getCameraPitchDegrees() {
        return targetPitchDegrees;
    }

    /**
     * Converts joystick input to a world-space direction using camera yaw.
     * Use this direction for movement, then rotate the avatar to face it. This produces
     * forward-walk turning instead of a dedicated left/right strafe or backpedal.
     */
    public Vector3 getMovementDirection(Vector3 out, float moveX, float moveY) {
        if (out == null) out = new Vector3();
        float yawRad = currentYawDegrees * MathUtils.degreesToRadians;
        movementForward.set(MathUtils.sin(yawRad), 0.0f, -MathUtils.cos(yawRad));
        movementRight.set(MathUtils.cos(yawRad), 0.0f, MathUtils.sin(yawRad));
        out.set(movementRight).scl(moveX).mulAdd(movementForward, moveY);
        if (out.len2() > 1.0f) out.nor();
        return out;
    }

    /** Desired body heading. Keep the current body yaw while the joystick is released. */
    public float getDesiredCharacterYawDegrees(float moveX, float moveY, float currentPlayerYaw) {
        getMovementDirection(movementScratch, moveX, moveY);
        if (movementScratch.len2() < 0.0064f) return currentPlayerYaw;
        return (float)Math.atan2(movementScratch.x, -movementScratch.z) * MathUtils.radiansToDegrees;
    }

    /** Frame-rate independent angular interpolation helper for the character controller. */
    public static float smoothCharacterYaw(float currentYaw, float desiredYaw,
                                           float turnSharpness, float deltaSeconds) {
        return lerpAngleDegrees(currentYaw, desiredYaw,
                expAlpha(turnSharpness, MathUtils.clamp(deltaSeconds, 0.0f, 0.05f)));
    }

    private static float expAlpha(float sharpness, float dt) {
        if (sharpness <= 0.0f || dt <= 0.0f) return 0.0f;
        return 1.0f - (float)Math.exp(-sharpness * dt);
    }

    private static float lerpAngleDegrees(float from, float to, float alpha) {
        float delta = ((to - from + 540.0f) % 360.0f) - 180.0f;
        return from + delta * alpha;
    }

    private static float wrapAngleDegrees(float angle) {
        angle %= 360.0f;
        if (angle > 180.0f) angle -= 360.0f;
        if (angle < -180.0f) angle += 360.0f;
        return angle;
    }
}
