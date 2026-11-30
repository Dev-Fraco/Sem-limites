package com.semlimites.camera;

import com.badlogic.gdx.InputAdapter;

/**
 * Captures camera swipes from the right/upper play area. Add UI processors before this
 * processor in an InputMultiplexer so buttons/joysticks keep priority over camera look.
 */
public final class CameraTouchInputProcessor extends InputAdapter {
    private static final int MAX_POINTERS = 20;
    private final ThirdPersonCameraController controller;
    private final boolean[] active = new boolean[MAX_POINTERS];
    private final float[] lastX = new float[MAX_POINTERS];
    private final float[] lastY = new float[MAX_POINTERS];

    private float screenWidth = 1.0f;
    private float screenHeight = 1.0f;
    private float minXRatio = 0.40f;
    private float maxYRatio = 0.82f;

    public CameraTouchInputProcessor(ThirdPersonCameraController controller) {
        if (controller == null) throw new IllegalArgumentException("controller cannot be null");
        this.controller = controller;
    }

    public void setScreenSize(float width, float height) {
        screenWidth = Math.max(1.0f, width);
        screenHeight = Math.max(1.0f, height);
    }

    /** Restrict look input to x >= minXRatio*width and y <= maxYRatio*height. */
    public void setLookRegion(float minXRatio, float maxYRatio) {
        this.minXRatio = clamp01(minXRatio);
        this.maxYRatio = clamp01(maxYRatio);
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (pointer < 0 || pointer >= MAX_POINTERS) return false;
        if (screenX < screenWidth * minXRatio || screenY > screenHeight * maxYRatio) return false;
        active[pointer] = true;
        lastX[pointer] = screenX;
        lastY[pointer] = screenY;
        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        if (pointer < 0 || pointer >= MAX_POINTERS || !active[pointer]) return false;
        float dx = screenX - lastX[pointer];
        float dy = screenY - lastY[pointer];
        lastX[pointer] = screenX;
        lastY[pointer] = screenY;
        controller.addLookDelta(dx, dy);
        return true;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        if (pointer < 0 || pointer >= MAX_POINTERS || !active[pointer]) return false;
        active[pointer] = false;
        return true;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        if (pointer < 0 || pointer >= MAX_POINTERS || !active[pointer]) return false;
        active[pointer] = false;
        return true;
    }

    /** Call this when the OS cancels touches or the screen loses focus. */
    public void cancelAllPointers() {
        for (int i = 0; i < active.length; i++) active[i] = false;
    }

    private static float clamp01(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
