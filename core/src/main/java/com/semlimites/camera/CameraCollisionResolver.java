package com.semlimites.camera;

import com.badlogic.gdx.math.Vector3;

/**
 * Adapter point for the game's existing world/physics collision query.
 *
 * Return the maximum safe arm length from pivot to the desired camera position.
 * Return desiredArmLength when there is no obstruction. The implementation must ignore
 * the local player capsule/character so the camera does not collide with its own model.
 */
public interface CameraCollisionResolver {
    float resolveSafeArmLength(Vector3 pivot, Vector3 desiredCameraPosition,
                               float desiredArmLength, float padding, float probeRadius);
}
