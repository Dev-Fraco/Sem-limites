package com.semlimites.world;

import com.badlogic.gdx.math.collision.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Muralha medieval do cenário, com torres nas extremidades e uma janela central de duas portinholas independentes.
 * A frente da muralha é a face -Z (a que vê quem chega); as portinholas abrem para dentro (+Z).
 *
 * A geometria é uma lista de caixas ({@link Box}) e duas folhas ({@link WindowLeaf}). O desenho e a colisão usam os
 * mesmos números: as caixas sólidas viram colisores de tiro, câmera e movimento; as folhas são atualizadas a cada
 * quadro, então a janela aberta deixa o tiro passar e a fechada o bloqueia.
 *
 * A base da janela (peitoril) é sólida e cobre toda a área da janela no plano, então o jogador não atravessa a
 * muralha, nem aberta nem fechada. O tiro passa acima do peitoril quando as folhas estão abertas.
 */
public final class MedievalWall {
    /** Caixa sólida: centro (x, y, z) e tamanho (sx, sy, sz), em coordenadas do mundo. */
    public record Box(float x, float y, float z, float sx, float sy, float sz) {}

    public static final float LENGTH_M = 16f;
    public static final float DEPTH_M = 1.0f;
    public static final float HEIGHT_M = 5.0f;
    public static final float TOWER_W_M = 2.4f;
    public static final float TOWER_DEPTH_M = 2.0f;
    public static final float TOWER_H_M = 6.4f;
    public static final float WINDOW_W_M = 3.0f;
    public static final float SILL_M = 1.6f;
    public static final float LINTEL_M = 3.8f;
    public static final float LEAF_T_M = 0.12f;
    public static final float LEAF_DELAY_RIGHT_S = 0.15f;
    /** Distância (no plano) até o centro da muralha para o botão de interação funcionar. */
    public static final float INTERACT_RANGE_M = 4.5f;

    private final float cx;
    private final float cz;
    private final List<Box> solids = new ArrayList<>();
    private final List<WindowLeaf> leaves = new ArrayList<>();
    private final List<BoundingBox> leafBoxes = new ArrayList<>();

    /** Muralha com a base centrada em (cx, cz). A frente é -Z; a janela fica virada para ela. */
    public MedievalWall(float cx, float cz) {
        this.cx = cx;
        this.cz = cz;
        float half = LENGTH_M / 2f, wh = WINDOW_W_M / 2f;
        // painéis sólidos à esquerda e à direita da janela
        addSolidX(-half, -wh, 0f, HEIGHT_M, DEPTH_M);
        addSolidX(wh, half, 0f, HEIGHT_M, DEPTH_M);
        // peitoril (sólido, cobre a janela no plano) e verga acima da janela
        addSolidX(-wh, wh, 0f, SILL_M, DEPTH_M);
        addSolidX(-wh, wh, LINTEL_M, HEIGHT_M, DEPTH_M);
        // torres nas extremidades (um pouco mais altas e mais profundas)
        solids.add(new Box(cx - half + TOWER_W_M / 2f, TOWER_H_M / 2f, cz, TOWER_W_M, TOWER_H_M, TOWER_DEPTH_M));
        solids.add(new Box(cx + half - TOWER_W_M / 2f, TOWER_H_M / 2f, cz, TOWER_W_M, TOWER_H_M, TOWER_DEPTH_M));
        // duas portinholas: dobradiça em cada batente, abrindo para dentro (+Z)
        float leafW = wh;
        leaves.add(new WindowLeaf(cx - wh, cz, SILL_M, leafW, LINTEL_M - SILL_M, LEAF_T_M, 1f, -1f, 0f));
        leaves.add(new WindowLeaf(cx + wh, cz, SILL_M, leafW, LINTEL_M - SILL_M, LEAF_T_M, -1f, 1f, LEAF_DELAY_RIGHT_S));
        for (WindowLeaf l : leaves) {          // limites iniciais (fechada); depois viram as caixas vivas do cenário
            BoundingBox bb = new BoundingBox();
            l.bounds(bb);
            leafBoxes.add(bb);
        }
    }

    private void addSolidX(float x0, float x1, float y0, float y1, float depth) {
        solids.add(new Box((x0 + x1) / 2f + cx, (y0 + y1) / 2f, cz, x1 - x0, y1 - y0, depth));
    }

    public List<Box> solids() { return solids; }
    public List<WindowLeaf> leaves() { return leaves; }
    public BoundingBox leafBounds(int i) { return leafBoxes.get(i); }
    public float centerX() { return cx; }
    public float centerZ() { return cz; }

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

    /**
     * Adiciona as caixas sólidas e as caixas das folhas ao cenário. Chamar uma vez. As caixas das folhas passam a ser
     * as do {@link Colliders}: {@link #update} as move, então o tiro e o movimento sempre veem a folha atual.
     */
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

    /** Verdadeiro se (x, z) está perto o bastante da muralha para interagir com a janela. */
    public boolean inInteractRange(float x, float z) {
        float dx = x - cx, dz = z - cz;
        return dx * dx + dz * dz <= INTERACT_RANGE_M * INTERACT_RANGE_M;
    }
}
