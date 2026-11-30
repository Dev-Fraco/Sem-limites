package com.semlimites.combat;

import com.badlogic.gdx.math.Vector3;

/**
 * Cápsula de hitbox: segmento A→B com raio r. Cada segmento de osso vira uma cápsula, e a posição dos ossos
 * vem do esqueleto animado a cada quadro. Puro cálculo (sem GL), testável no JVM.
 */
public final class Capsule {
    public final BodyRegion region;
    public final Vector3 a = new Vector3();
    public final Vector3 b = new Vector3();
    public final float radius;

    public Capsule(BodyRegion region, float radius) {
        this.region = region;
        this.radius = radius;
    }

    public Capsule set(Vector3 pa, Vector3 pb) {
        a.set(pa);
        b.set(pb);
        return this;
    }

    /**
     * Menor t ≥ 0 em que o raio O + tD (D unitário) toca a cápsula, ou {@link Float#NaN} se não toca.
     * Se a origem já está dentro, devolve 0.
     */
    public float raycast(Vector3 o, Vector3 d) {
        if (distanceToSegmentSq(o) <= radius * radius) return 0f;
        float best = Float.NaN;
        float t = sphere(o, d, a);
        best = min(best, t);
        t = sphere(o, d, b);
        best = min(best, t);
        t = cylinder(o, d);
        best = min(best, t);
        return best;
    }

    /** Distância ao quadrado de um ponto ao segmento A→B. */
    private float distanceToSegmentSq(Vector3 p) {
        float vx = b.x - a.x, vy = b.y - a.y, vz = b.z - a.z;
        float len2 = vx * vx + vy * vy + vz * vz;
        float t = len2 < 1e-12f ? 0f : ((p.x - a.x) * vx + (p.y - a.y) * vy + (p.z - a.z) * vz) / len2;
        t = Math.max(0f, Math.min(1f, t));
        float dx = a.x + vx * t - p.x, dy = a.y + vy * t - p.y, dz = a.z + vz * t - p.z;
        return dx * dx + dy * dy + dz * dz;
    }

    private static float min(float x, float y) {
        if (Float.isNaN(x)) return y;
        if (Float.isNaN(y)) return x;
        return Math.min(x, y);
    }

    private float sphere(Vector3 o, Vector3 d, Vector3 c) {
        float ox = o.x - c.x, oy = o.y - c.y, oz = o.z - c.z;
        float bq = ox * d.x + oy * d.y + oz * d.z;
        float cq = ox * ox + oy * oy + oz * oz - radius * radius;
        if (cq <= 0f) return 0f;                       // origem dentro da esfera
        float disc = bq * bq - cq;
        if (disc < 0f) return Float.NaN;
        float t = -bq - (float) Math.sqrt(disc);
        return t >= 0f ? t : Float.NaN;
    }

    private float cylinder(Vector3 o, Vector3 d) {
        float vx = b.x - a.x, vy = b.y - a.y, vz = b.z - a.z;
        float len = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (len < 1e-6f) return Float.NaN;
        float nx = vx / len, ny = vy / len, nz = vz / len;
        float ox = o.x - a.x, oy = o.y - a.y, oz = o.z - a.z;
        float on = ox * nx + oy * ny + oz * nz;
        float ppx = ox - on * nx, ppy = oy - on * ny, ppz = oz - on * nz;      // origem no plano ⟂ eixo
        float dn = d.x * nx + d.y * ny + d.z * nz;
        float dpx = d.x - dn * nx, dpy = d.y - dn * ny, dpz = d.z - dn * nz;  // direção no plano ⟂ eixo
        float aq = dpx * dpx + dpy * dpy + dpz * dpz;
        if (aq < 1e-8f) return Float.NaN;               // raio paralelo ao eixo
        float bq = ppx * dpx + ppy * dpy + ppz * dpz;
        float cq = ppx * ppx + ppy * ppy + ppz * ppz - radius * radius;
        float disc = bq * bq - aq * cq;
        if (disc < 0f) return Float.NaN;
        float sq = (float) Math.sqrt(disc);
        float t1 = (-bq - sq) / aq, t2 = (-bq + sq) / aq;
        float best = Float.NaN;
        for (float t : new float[]{t1, t2}) {
            if (t < 0f) continue;
            float h = on + t * dn;                     // altura ao longo do eixo a partir de A
            if (h >= 0f && h <= len) {
                best = Float.isNaN(best) ? t : Math.min(best, t);
            }
        }
        return best;
    }
}
