package com.semlimites.camera;

/** Pure math helpers for small tests and the avatar movement controller. */
public final class CameraMath {
    private CameraMath() { }

    /** yaw=0 faces -Z; positive moveX means right; positive moveY means forward. */
    public static float movementYawDegrees(float cameraYawDegrees, float moveX, float moveY) {
        if (Math.abs(moveX) + Math.abs(moveY) < 0.0001f) return cameraYawDegrees;
        double yaw = Math.toRadians(cameraYawDegrees);
        float forwardX = (float)Math.sin(yaw);
        float forwardZ = (float)-Math.cos(yaw);
        float rightX = (float)Math.cos(yaw);
        float rightZ = (float)Math.sin(yaw);
        float x = rightX * moveX + forwardX * moveY;
        float z = rightZ * moveX + forwardZ * moveY;
        return (float)Math.toDegrees(Math.atan2(x, -z));
    }

    public static float wrapDegrees(float value) {
        value %= 360.0f;
        if (value > 180.0f) value -= 360.0f;
        if (value < -180.0f) value += 360.0f;
        return value;
    }
}
