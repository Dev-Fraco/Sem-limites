package com.semlimites.world;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Muralha implantável em U (como o gelo do Free Fire): aparece na frente do jogador ao usar o botão de parede. O centro
 * reto tem uma janela com duas portinholas; as pontas se curvam para o jogador.
 *
 * Geometria: um eixo {@code u} ao longo da muralha e um eixo {@code v} do vértice do U para as pontas (que apontam
 * para o jogador). A linha da muralha é {@code off(s)} para {@code s} entre {@code -WIDTH/2} e {@code +WIDTH/2}: plana
 * no centro (onde fica a janela) e curvada nas pontas. A geometria é cortada em segmentos; cada segmento vira uma
 * caixa de colisão (tiro, câmera e movimento) e um pedaço do desenho, então o que se vê é o que bloqueia.
 *
 * A base (peitoril) cobre toda a janela no plano, então o jogador não atravessa a muralha. O tiro passa acima do
 * peitoril quando as portinholas estão abertas e para na muralha quando estão fechadas.
 */
public final class MedievalWall {
    /** Caixa de colisão (eixos alinhados) em coordenadas do mundo. */
    public record Box(float x, float y, float z, float sx, float sy, float sz) {}

    /** Pedaço do desenho: segmento de centro (cx, cz), direção (dx, dz) unitária, comprimento e faixa de altura. */
    public record Seg(float cx, float cz, float dx, float dz, float len, float thick, float y0, float y1) {}

    public static final float WIDTH_M = 6.0f;      // largura total (ponta a ponta), menor que a muralha de treino
    public static final float DEPTH_M = 1.6f;      // quanto as pontas avançam para o jogador
    public static final float HEIGHT_M = 3.2f;
    public static final float WINDOW_W_M = 2.2f;
    public static final float SILL_M = 0.9f;
    public static final float LINTEL_M = 2.5f;
    public static final float THICK_M = 0.45f;
    public static final float SEG_M = 0.25f;       // comprimento de cada segmento (curva suave)
    public static final float REACH_M = 3.0f;      // distância do jogador até o vértice do U quando implantada
    public static final float INTERACT_RANGE_M = 4.5f;

    private final float ox, oz;                     // vértice do U (centro da muralha)
    private final float ux, uz;                     // eixo ao longo da muralha
    private final float vx, vz;                     // do vértice para as pontas (em direção ao jogador)
    private final List<Box> solids = new ArrayList<>();
    private final List<Seg> segs = new ArrayList<>();
    private final List<WindowLeaf> leaves = new ArrayList<>();
    private final List<BoundingBox> leafBoxes = new ArrayList<>();

    /** Muralha com o vértice em (ox, oz), eixo (ux, uz) ao longo da parede e (vx, vz) para as pontas. Unitários e alinhados. */
    public MedievalWall(float ox, float oz, float ux, float uz, float vx, float vz) {
        this.ox = ox;
        this.oz = oz;
        this.ux = ux;
        this.uz = uz;
        this.vx = vx;
        this.vz = vz;
        buildSegments();
        buildLeaves();
        for (WindowLeaf l : leaves) {
            BoundingBox bb = new BoundingBox();
            l.bounds(bb);
            leafBoxes.add(bb);
        }
    }

    /**
     * Muralha na frente do jogador, com a frente do corpo arredondada para o eixo cardeal (mesma regra da parede de
     * caixas). O vértice fica a {@link #REACH_M} à frente; as pontas ficam voltadas para o jogador.
     */
    public static MedievalWall forPlayer(float px, float pz, float fwdX, float fwdZ) {
        return forPlayer(px, pz, fwdX, fwdZ, REACH_M);
    }

    /** Como {@link #forPlayer(float, float, float, float)}, com o vértice a {@code reachM} metros à frente. */
    public static MedievalWall forPlayer(float px, float pz, float fwdX, float fwdZ, float reachM) {
        float fx = 0f, fz = 0f;
        if (Math.abs(fwdZ) >= Math.abs(fwdX)) fz = fwdZ < 0f ? -1f : 1f;
        else fx = fwdX < 0f ? -1f : 1f;
        if (fx == 0f && fz == 0f) fz = 1f;
        float cx = px + fx * reachM, cz = pz + fz * reachM;
        return new MedievalWall(cx, cz, -fz, fx, -fx, -fz);
    }

    /** Deslocamento do U no ponto {@code s} ao longo da parede (0 no centro, curvado nas pontas). */
    static float offset(float s) {
        float half = WIDTH_M / 2f, win = WINDOW_W_M / 2f;
        float a = Math.abs(s);
        if (a <= win) return 0f;
        float t = (a - win) / (half - win);
        return DEPTH_M * t * t;
    }

    /** Coordenadas do mundo do ponto {@code s} ao longo da parede (-WIDTH/2 a +WIDTH/2). */
    public float worldX(float s) { return ox + ux * s + vx * offset(s); }
    public float worldZ(float s) { return oz + uz * s + vz * offset(s); }

    private void buildSegments() {
        float half = WIDTH_M / 2f, win = WINDOW_W_M / 2f;
        int n = Math.max(1, Math.round(WIDTH_M / SEG_M));
        for (int i = 0; i < n; i++) {
            float s0 = -half + i * WIDTH_M / n, s1 = s0 + WIDTH_M / n;
            float x0 = worldX(s0), z0 = worldZ(s0), x1 = worldX(s1), z1 = worldZ(s1);
            float dx = x1 - x0, dz = z1 - z0;
            float len = (float) Math.sqrt(dx * dx + dz * dz);
            if (len < 1e-5f) continue;
            float dirX = dx / len, dirZ = dz / len;
            float cx = (x0 + x1) / 2f, cz = (z0 + z1) / 2f;
            boolean inWindow = (s0 + s1) / 2f > -win && (s0 + s1) / 2f < win;
            if (inWindow) {
                addSeg(cx, cz, dirX, dirZ, len, 0f, SILL_M);          // peitoril (sólido)
                addSeg(cx, cz, dirX, dirZ, len, LINTEL_M, HEIGHT_M);  // verga
            } else {
                addSeg(cx, cz, dirX, dirZ, len, 0f, HEIGHT_M);
            }
        }
    }

    private void addSeg(float cx, float cz, float dx, float dz, float len, float y0, float y1) {
        segs.add(new Seg(cx, cz, dx, dz, len, THICK_M, y0, y1));
        // caixa de colisão: a menor caixa alinhada aos eixos que contém o retângulo girado
        float hx = Math.abs(dx) * len / 2f + Math.abs(dz) * THICK_M / 2f;
        float hz = Math.abs(dz) * len / 2f + Math.abs(dx) * THICK_M / 2f;
        solids.add(new Box(cx, (y0 + y1) / 2f, cz, 2f * hx, y1 - y0, 2f * hz));
    }

    private void buildLeaves() {
        float w = WINDOW_W_M / 2f;
        // dobradiça em cada batente; cada folha vai até o centro e abre para dentro (-v)
        float lx = ox + ux * -w, lz = oz + uz * -w;
        float rx = ox + ux * w, rz = oz + uz * w;
        float h = LINTEL_M - SILL_M;
        leaves.add(new WindowLeaf(lx, lz, ux, uz, -vx, -vz, SILL_M, w, h, THICK_M / 3f, 0f));
        leaves.add(new WindowLeaf(rx, rz, -ux, -uz, -vx, -vz, SILL_M, w, h, THICK_M / 3f, 0.15f));
    }

    public List<Box> solids() { return solids; }
    public List<Seg> segments() { return segs; }
    public List<WindowLeaf> leaves() { return leaves; }
    public BoundingBox leafBounds(int i) { return leafBoxes.get(i); }
    public float centerX() { return ox; }
    public float centerZ() { return oz; }
    public float axisX() { return ux; }
    public float axisZ() { return uz; }
    public float towardX() { return vx; }
    public float towardZ() { return vz; }

    /** Abre a janela se estiver fechada; fecha se estiver aberta ou abrindo. */
    public void toggleWindow() {
        boolean open = !wantsAnyOpen();
        for (WindowLeaf l : leaves) l.setOpen(open);
    }

    public boolean wantsAnyOpen() {
        for (WindowLeaf l : leaves) if (l.wantsOpen()) return true;
        return false;
    }

    /** Verdadeiro quando as duas portinholas estão totalmente abertas (a janela deixa o tiro passar). */
    public boolean windowOpen() {
        for (WindowLeaf l : leaves) if (!l.fullyOpen()) return false;
        return true;
    }

    /** Adiciona as caixas sólidas e as caixas das folhas ao cenário. Chamar uma vez. */
    public void registerColliders(Colliders colliders) {
        for (Box b : solids) colliders.addBox(b.x(), b.y(), b.z(), b.sx(), b.sy(), b.sz());
        for (int i = 0; i < leaves.size(); i++) {
            BoundingBox init = leafBoxes.get(i);
            BoundingBox live = colliders.addBox(
                    (init.min.x + init.max.x) / 2f, (init.min.y + init.max.y) / 2f, (init.min.z + init.max.z) / 2f,
                    init.max.x - init.min.x, init.max.y - init.min.y, init.max.z - init.min.z);
            leafBoxes.set(i, live);
        }
    }

    /** Avança as portinholas e atualiza as caixas de colisão delas. */
    public void update(float dt) {
        for (int i = 0; i < leaves.size(); i++) {
            WindowLeaf l = leaves.get(i);
            l.update(dt);
            l.bounds(leafBoxes.get(i));
        }
    }

    /**
     * Se pode implantar esta muralha: dentro da arena, sem bater em obstáculo existente nem no jogador. {@code colliders}
     * são os obstáculos atuais; {@code playerRadius} é o raio do jogador no plano.
     */
    public boolean canPlace(Colliders colliders, float arenaHalfM, float px, float pz, float playerRadius) {
        for (Box b : solids) {
            float minX = b.x() - b.sx() / 2f, maxX = b.x() + b.sx() / 2f;
            float minZ = b.z() - b.sz() / 2f, maxZ = b.z() + b.sz() / 2f;
            if (Math.abs(minX) > arenaHalfM || Math.abs(maxX) > arenaHalfM
                    || Math.abs(minZ) > arenaHalfM || Math.abs(maxZ) > arenaHalfM) return false;
            float dx = Math.max(0f, Math.max(minX - px, px - maxX));
            float dz = Math.max(0f, Math.max(minZ - pz, pz - maxZ));
            if (dx * dx + dz * dz < playerRadius * playerRadius) return false;
            BoundingBox candidate = new BoundingBox(
                    new Vector3(minX, b.y() - b.sy() / 2f, minZ),
                    new Vector3(maxX, b.y() + b.sy() / 2f, maxZ));
            for (BoundingBox o : colliders.boxes()) {
                if (o.intersects(candidate)) return false;
            }
        }
        return true;
    }

    /** Verdadeiro se (x, z) está perto o bastante desta muralha para interagir com a janela. */
    public boolean inInteractRange(float x, float z) {
        float dx = x - ox, dz = z - oz;
        return dx * dx + dz * dz <= INTERACT_RANGE_M * INTERACT_RANGE_M;
    }
}
