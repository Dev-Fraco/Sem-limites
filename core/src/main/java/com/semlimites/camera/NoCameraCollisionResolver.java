package com.semlimites.camera;

import com.badlogic.gdx.math.Vector3;

/** Use only for isolated camera tests; connect the real world collision query in-game. */
public final class NoCameraCollisionResolver implements CameraCollisionResolver {
    @Override
    public float resolveSafeArmLength(Vector3 pivot, Vector3 desiredCameraPosition,
                                      float desiredArmLength, float padding, float probeRadius) {
        return desiredArmLength;
    }
}
