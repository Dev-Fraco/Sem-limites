package com.semlimites.combat;

import com.badlogic.gdx.math.Vector3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Hitboxes ligadas ao esqueleto: cada segmento entre dois ossos vira uma cápsula da região correspondente.
 * As posições vêm do esqueleto animado (mundo) a cada quadro. Nomes e raios estão aqui, em um único lugar.
 *
 * Região pelo osso, não pela altura: o pescoço é o segmento Neck→Head; a cabeça é Head→HeadTop_End; o tronco vai
 * do quadril ao pescoço; cada braço e cada perna têm o seu segmento.
 */
public final class SkeletonLayout {
    private SkeletonLayout() {}

    /**
     * Ponto de articulação: um osso (cabeça do osso) ou um ponto entre ele e o próximo osso da cadeia
     * ({@code f} = 0 é a cabeça do osso, 1 é a cabeça do próximo). Permite terminar o tronco abaixo do pescoço.
     */
    public static final class Point {
        public final String bone;
        public final String next;
        public final float f;

        private Point(String bone, String next, float f) {
            this.bone = bone;
            this.next = next;
            this.f = f;
        }

        public static Point at(String bone) { return new Point(bone, null, 0f); }
        public static Point between(String bone, String next, float f) { return new Point(bone, next, f); }

        Vector3 resolve(Map<String, Vector3> bones, Vector3 out) {
            Vector3 a = bones.get(bone);
            if (a == null) return null;
            if (next == null || f == 0f) return out.set(a);
            Vector3 b = bones.get(next);
            if (b == null) return out.set(a);
            return out.set(a).lerp(b, f);
        }
    }

    public static final class Segment {
        public final BodyRegion region;
        public final Point from;
        public final Point to;
        public final float radius;

        Segment(BodyRegion region, Point from, Point to, float radius) {
            this.region = region;
            this.from = from;
            this.to = to;
            this.radius = radius;
        }
    }

    /**
     * Segmentos do personagem humanoide do Ara (nomes Mixamo). Raios em metros. Medidas do rig exportado
     * (rig.json): Spine2 vai de 1,287 m a 1,654 m (Neck); Neck de 1,654 m a 1,756 m (Head); Head até 1,92 m.
     * O tronco termina em 80% do osso do peito, para não cobrir o pescoço com a esfera da ponta.
     */
    public static List<Segment> standard() {
        List<Segment> s = new ArrayList<>();
        s.add(new Segment(BodyRegion.HEAD, Point.between("Head", "HeadTop_End", 0.5f), Point.at("HeadTop_End"), 0.10f));
        s.add(new Segment(BodyRegion.NECK, Point.at("Neck"), Point.at("Head"), 0.075f));
        s.add(new Segment(BodyRegion.TORSO, Point.at("Hips"), Point.at("Spine"), 0.15f));
        s.add(new Segment(BodyRegion.TORSO, Point.at("Spine"), Point.at("Spine1"), 0.155f));
        s.add(new Segment(BodyRegion.TORSO, Point.at("Spine1"), Point.at("Spine2"), 0.16f));
        s.add(new Segment(BodyRegion.TORSO, Point.at("Spine2"), Point.between("Spine2", "Neck", 0.8f), 0.12f));
        for (String side : new String[]{"Left", "Right"}) {
            BodyRegion arm = side.equals("Left") ? BodyRegion.ARM_LEFT : BodyRegion.ARM_RIGHT;
            BodyRegion leg = side.equals("Left") ? BodyRegion.LEG_LEFT : BodyRegion.LEG_RIGHT;
            s.add(new Segment(arm, Point.at(side + "Shoulder"), Point.at(side + "Arm"), 0.055f));
            s.add(new Segment(arm, Point.at(side + "Arm"), Point.at(side + "ForeArm"), 0.05f));
            s.add(new Segment(arm, Point.at(side + "ForeArm"), Point.at(side + "Hand"), 0.045f));
            s.add(new Segment(leg, Point.at(side + "UpLeg"), Point.at(side + "Leg"), 0.085f));
            s.add(new Segment(leg, Point.at(side + "Leg"), Point.at(side + "Foot"), 0.07f));
        }
        return s;
    }

    /**
     * Constrói as cápsulas a partir das posições dos ossos (mundo). Osso ausente = segmento ignorado.
     *
     * @param bones posição mundial da cabeça de cada osso, pelo nome
     * @param out   cápsulas são acrescentadas aqui (reutilize a lista entre quadros)
     */
    public static void build(Map<String, Vector3> bones, List<Segment> segments, List<Capsule> out) {
        out.clear();
        Vector3 a = new Vector3(), b = new Vector3();
        for (Segment seg : segments) {
            if (seg.from.resolve(bones, a) == null || seg.to.resolve(bones, b) == null) continue;
            out.add(new Capsule(seg.region, seg.radius).set(a, b));
        }
    }
}
