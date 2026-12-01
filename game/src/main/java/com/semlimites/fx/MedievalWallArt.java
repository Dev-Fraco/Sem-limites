package com.semlimites.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.semlimites.world.MedievalWall;
import com.semlimites.world.WindowLeaf;
import net.mgsx.gltf.scene3d.attributes.PBRColorAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRFloatAttribute;
import net.mgsx.gltf.scene3d.attributes.PBRTextureAttribute;
import net.mgsx.gltf.scene3d.scene.Scene;
import net.mgsx.gltf.scene3d.scene.SceneManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Visual de uma muralha implantada ({@link MedievalWall}): em U, com pedra, torres nas pontas, merlões, emblema SEM
 * LIMITES, lanternas e as duas portinholas da janela. Surge do chão com uma animação curta (como o gelo do Free Fire).
 *
 * A geometria usa os mesmos segmentos das caixas de colisão. As portinholas são cenas com a mesma rotação do núcleo
 * ({@link WindowLeaf}), atualizadas por {@link #update(float)}. Texturas são geradas em código e compartilhadas por
 * todas as muralhas.
 */
public final class MedievalWallArt implements Disposable {
    private static final long ATTRS = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal
            | VertexAttributes.Usage.TextureCoordinates;
    /** Tempo de surgimento (s). */
    public static final float RISE_S = 0.45f;

    /** Texturas compartilhadas (criadas uma vez). */
    private static Shared shared;

    private final MedievalWall wall;
    private final SceneManager sm;
    private final List<Model> models = new ArrayList<>();
    private final List<Rising> rising = new ArrayList<>();
    private final List<Scene> leafScenes = new ArrayList<>();
    private final List<Light> lights = new ArrayList<>();
    private final Matrix4 scratch = new Matrix4();
    private float riseT;

    /** Uma peça que sobe do chão: a instância e a transformação de repouso. */
    private static final class Rising {
        final ModelInstance inst;
        final Matrix4 base;
        Rising(ModelInstance inst) {
            this.inst = inst;
            this.base = new Matrix4(inst.transform);
        }
    }

    private static final class Light {
        final PointLight light;
        Light(PointLight light) { this.light = light; }
    }

    /** Texturas: pedra, madeira, tecido e emblema. */
    private static final class Shared {
        final Texture stone, wood, emblem;
        final List<Texture> all = new ArrayList<>();
        Shared() {
            stone = track(textureFrom(stonePixmap()));
            wood = track(textureFrom(woodPixmap()));
            emblem = track(textureFrom(rotate90(emblemPixmap())));   // o UV da face deita o texto: pré-gira
            stone.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
            wood.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        }
        Texture track(Texture t) { all.add(t); return t; }
    }

    private static Shared shared() {
        if (shared == null) shared = new Shared();
        return shared;
    }

    /** Libera as texturas compartilhadas (ao sair da sala de treino). */
    public static void disposeShared() {
        if (shared == null) return;
        for (Texture t : shared.all) t.dispose();
        shared = null;
    }

    /**
     * Monta o visual da muralha.
     *
     * @param withLights se esta muralha acende as luzes das lanternas (o sombreador tem um número pequeno de luzes
     *                   pontuais: acenda só uma muralha por vez)
     */
    public MedievalWallArt(MedievalWall wall, SceneManager sm, Environment env, boolean withLights) {
        this.wall = wall;
        this.sm = sm;
        Shared t = shared();
        ModelBuilder mb = new ModelBuilder();

        // corpo: uma malha só, com UV contínuo ao longo da curva (a pedra não recomeça em cada segmento)
        add(new ModelInstance(buildBody(mb, t.stone)));

        // merlões no topo, um a cada dois segmentos de altura cheia
        Model merlon = track(mb.createBox(0.3f, 0.4f, 0.5f, pbrTexture(t.stone, 1f, 1f), ATTRS));
        List<MedievalWall.Seg> segs = wall.segments();
        for (int i = 0; i < segs.size(); i += 2) {
            MedievalWall.Seg s = segs.get(i);
            if (s.y1() < MedievalWall.HEIGHT_M - 1e-3f) continue;
            ModelInstance inst = new ModelInstance(merlon);
            setBasis(inst.transform, s.dx(), s.dz(), 1f, 1f, 1f, s.cx(), MedievalWall.HEIGHT_M + 0.2f, s.cz());
            add(inst);
        }

        // torres nas duas pontas
        Model tower = track(mb.createCylinder(1.1f, MedievalWall.HEIGHT_M + 0.5f, 1.1f, 14,
                pbrTexture(t.stone, 1f, 2f), ATTRS));
        for (float sSign : new float[]{-1f, 1f}) {
            float s = sSign * MedievalWall.WIDTH_M / 2f;
            float x = wall.worldX(s), z = wall.worldZ(s);
            ModelInstance inst = new ModelInstance(tower, x, (MedievalWall.HEIGHT_M + 0.5f) / 2f, z);
            add(inst);
        }

        // emblema SEM LIMITES: acima da verga e no peitoril, na face da frente (lado do jogador)
        float fx = wall.towardX(), fz = wall.towardZ(), ux = wall.axisX(), uz = wall.axisZ();
        float fdx = wall.centerX() + fx * (MedievalWall.THICK_M / 2f + 0.03f);
        float fdz = wall.centerZ() + fz * (MedievalWall.THICK_M / 2f + 0.03f);
        Model plate = track(mb.createBox(0.9f, 0.9f, 0.06f, pbrTexture(t.emblem, 1f, 1f), ATTRS));
        Model sillPlate = track(mb.createBox(0.9f, 0.5f, 0.06f, pbrTexture(t.emblem, 1f, 1f), ATTRS));
        ModelInstance top = new ModelInstance(plate);
        setBasis(top.transform, ux, uz, 1f, 1f, 1f, fdx, (MedievalWall.LINTEL_M + MedievalWall.HEIGHT_M) / 2f, fdz,
                fx, fz);
        add(top);
        ModelInstance low = new ModelInstance(sillPlate);
        setBasis(low.transform, ux, uz, 1f, 1f, 1f, fdx, MedievalWall.SILL_M / 2f, fdz, fx, fz);
        add(low);

        // lanternas: peça brilhante em cada lado da janela, com luz pontual se for a muralha que acende
        Material lantern = pbrColor(1f, 0.82f, 0.42f, 0.3f, 0f);
        Model lanternModel = track(mb.createBox(0.22f, 0.32f, 0.22f, lantern, ATTRS));
        for (float sSign : new float[]{-1f, 1f}) {
            float s = sSign * (MedievalWall.WINDOW_W_M / 2f + 0.55f);
            float lx = wall.worldX(s) + fx * 0.22f, lz = wall.worldZ(s) + fz * 0.22f;
            add(new ModelInstance(lanternModel, lx, 2.2f, lz));
            if (withLights) {
                PointLight pl = new PointLight().set(1f, 0.72f, 0.38f, lx, 2.3f, lz, 2.5f);
                env.add(pl);
                lights.add(new Light(pl));
            }
        }

        // portinholas: cada folha é uma cena cuja transformação vem do núcleo (sync)
        for (WindowLeaf leaf : wall.leaves()) {
            Model leafModel = buildLeafModel(mb, leaf);
            Scene s = new Scene(new ModelInstance(leafModel));
            sm.addScene(s);
            leafScenes.add(s);
        }
        sync();
        setRise(0f);
    }

    /** Malha da parede: faces da frente e de trás e topo de cada segmento, com UV contínuo ao longo do arco. */
    private Model buildBody(ModelBuilder mb, Texture stone) {
        mb.begin();
        MeshPartBuilder p = mb.part("muro", GL20.GL_TRIANGLES, ATTRS, pbrTexture(stone, 1f, 1f));
        float fx = wall.towardX(), fz = wall.towardZ();
        float arc = 0f;
        for (MedievalWall.Seg s : wall.segments()) {
            float half = s.len() / 2f + 0.03f, t = s.thick() / 2f;   // 3 cm de sobreposição: fecha as emendas da curva
            float nx = -s.dz(), nz = s.dx();                       // perpendicular ao segmento
            if (nx * fx + nz * fz < 0f) { nx = -nx; nz = -nz; }     // nx,nz aponta para o jogador (face da frente)
            p.setUVRange(arc / 1.5f, 0f, (arc + s.len()) / 1.5f, (s.y1() - s.y0()) / 1.5f);
            quad(p, s, half, nx * t, nz * t, s.y0(), s.y1(), nx, nz);     // frente
            quad(p, s, -half, -nx * t, -nz * t, s.y0(), s.y1(), -nx, -nz); // trás (sentido invertido)
            if (s.y1() >= MedievalWall.HEIGHT_M - 1e-3f) {
                top(p, s, half, nx * t, nz * t);                        // topo do muro
            }
            arc += s.len();
        }
        return mb.end();
    }

    /** Um retângulo vertical da face: de (-half..+half) ao longo do segmento, deslocado (ox, oz), entre y0 e y1. */
    private static void quad(MeshPartBuilder p, MedievalWall.Seg s, float half, float ox, float oz,
                             float y0, float y1, float nx, float nz) {
        float dx = s.dx(), dz = s.dz();
        float cx = s.cx() + ox, cz = s.cz() + oz;
        Vector3 a = new Vector3(cx - dx * half, y0, cz - dz * half);
        Vector3 b = new Vector3(cx + dx * half, y0, cz + dz * half);
        Vector3 c = new Vector3(cx + dx * half, y1, cz + dz * half);
        Vector3 d = new Vector3(cx - dx * half, y1, cz - dz * half);
        p.rect(a, b, c, d, new Vector3(nx, 0f, nz));
    }

    /** Topo do segmento (y = HEIGHT), de um lado ao outro da espessura. */
    private static void top(MeshPartBuilder p, MedievalWall.Seg s, float half, float ox, float oz) {
        float dx = s.dx(), dz = s.dz(), y = MedievalWall.HEIGHT_M;
        float cx = s.cx(), cz = s.cz();
        Vector3 a = new Vector3(cx - dx * half - ox, y, cz - dz * half - oz);
        Vector3 b = new Vector3(cx + dx * half - ox, y, cz + dz * half - oz);
        Vector3 c = new Vector3(cx + dx * half + ox, y, cz + dz * half + oz);
        Vector3 d = new Vector3(cx - dx * half + ox, y, cz - dz * half + oz);
        p.rect(a, b, c, d, new Vector3(0f, 1f, 0f));
    }

    private void add(ModelInstance inst) {
        rising.add(new Rising(inst));
        sm.addScene(new Scene(inst));
    }

    /**
     * Posiciona um modelo de caixa unitária: eixo X ao longo de (dx, dz), comprimento {@code len}, altura {@code h},
     * espessura {@code thick} (eixo Z na perpendicular, ou no eixo informado por (zx, zz) quando não for a perpendicular).
     */
    private static void setBasis(Matrix4 m, float dx, float dz, float len, float h, float thick,
                                 float cx, float cy, float cz) {
        setBasis(m, dx, dz, len, h, thick, cx, cy, cz, -dz, dx);
    }

    private static void setBasis(Matrix4 m, float dx, float dz, float len, float h, float thick,
                                 float cx, float cy, float cz, float zx, float zz) {
        // colunas: X = dir * len, Y = up * h, Z = (zx, zz) * thick
        float[] v = {
                dx * len, 0f, dz * len, 0f,
                0f, h, 0f, 0f,
                zx * thick, 0f, zz * thick, 0f,
                cx, cy, cz, 1f};
        m.set(v);
    }

    /** Aplica a abertura atual de cada portinhola às cenas. Chamar a cada quadro (junto com {@link #update}). */
    public void sync() {
        List<WindowLeaf> leaves = wall.leaves();
        for (int i = 0; i < leaves.size(); i++) {
            WindowLeaf l = leaves.get(i);
            float c = (float) Math.cos(l.angleRad()), s = (float) Math.sin(l.angleRad());
            // x' = c*e1 + s*e2 (comprimento da folha); z' = -s*e1 + c*e2 (espessura); a dobradiça é a origem
            float xx = c * l.e1x() + s * l.e2x(), xz = c * l.e1z() + s * l.e2z();
            float zx = -s * l.e1x() + c * l.e2x(), zz = -s * l.e1z() + c * l.e2z();
            // o modelo da folha já está deslocado (centro em w/2, h/2): a origem da instância é a dobradiça na base
            float[] v = {
                    xx, 0f, xz, 0f,
                    0f, 1f, 0f, 0f,
                    zx, 0f, zz, 0f,
                    l.hingeX(), l.bottomY(), l.hingeZ(), 1f};
            leafScenes.get(i).modelInstance.transform.set(v);
        }
    }

    /** Avança o surgimento e a abertura das portinholas. */
    public void update(float dt) {
        if (riseT < RISE_S) {
            riseT = Math.min(RISE_S, riseT + dt);
            float k = riseT / RISE_S;
            setRise(1f - (1f - k) * (1f - k));           // desacelera ao final
        }
        sync();
    }

    /** Escala as peças do corpo em Y (0 = no chão, 1 = altura total). As portinholas não entram aqui. */
    private void setRise(float k) {
        float kk = Math.max(0.02f, k);
        scratch.idt().scl(1f, kk, 1f);
        for (Rising r : rising) {
            r.inst.transform.set(scratch).mul(r.base);
        }
    }

    private Model buildLeafModel(ModelBuilder mb, WindowLeaf leaf) {
        float w = leaf.width(), h = leaf.height(), t = leaf.thickness();
        mb.begin();
        mb.part("madeira", GL20.GL_TRIANGLES, ATTRS, pbrTexture(shared().wood, Math.max(1f, w / 0.9f), Math.max(1f, h / 1.2f)))
                .box(w / 2f, h / 2f, 0f, w, h, t);
        Material iron = pbrColor(0.18f, 0.18f, 0.2f, 0.7f, 0.35f);
        for (float fy : new float[]{0.28f, 0.72f}) {
            for (float side : new float[]{-1f, 1f}) {
                mb.part("ferro", GL20.GL_TRIANGLES, ATTRS, iron)
                        .box(w / 2f, h * fy, side * (t / 2f + 0.012f), w * 0.94f, 0.07f, 0.03f);
            }
        }
        mb.part("ferro", GL20.GL_TRIANGLES, ATTRS, iron)
                .box(w * 0.8f, h * 0.5f, t / 2f + 0.05f, 0.08f, 0.08f, 0.1f);
        Model m = mb.end();
        models.add(m);
        return m;
    }

    /** Remove as luzes desta muralha do ambiente (ao sair da sala). */
    public void removeLights(Environment env) {
        for (Light l : lights) env.remove(l.light);
        lights.clear();
    }

    private static Material pbrColor(float r, float g, float b, float roughness, float metallic) {
        return new Material(PBRColorAttribute.createBaseColorFactor(new Color(r, g, b, 1f)),
                PBRFloatAttribute.createRoughness(roughness), PBRFloatAttribute.createMetallic(metallic));
    }

    private static Material pbrTexture(Texture t, float scaleU, float scaleV) {
        PBRTextureAttribute a = PBRTextureAttribute.createBaseColorTexture(t);
        a.scaleU = scaleU;
        a.scaleV = scaleV;
        return new Material(a, PBRFloatAttribute.createRoughness(0.85f), PBRFloatAttribute.createMetallic(0f));
    }

    /** Como {@link #pbrTexture}, com deslocamento horizontal (a textura continua de um segmento para o próximo). */
    private static Material pbrTextureOffset(Texture t, float scaleU, float scaleV, float offsetU) {
        PBRTextureAttribute a = PBRTextureAttribute.createBaseColorTexture(t);
        a.scaleU = scaleU;
        a.scaleV = scaleV;
        a.offsetU = offsetU;
        return new Material(a, PBRFloatAttribute.createRoughness(0.85f), PBRFloatAttribute.createMetallic(0f));
    }

    private Model track(Model m) {
        models.add(m);
        return m;
    }

    static Texture textureFrom(Pixmap p) {
        Texture t = new Texture(p);
        p.dispose();
        return t;
    }

    // ---------- texturas procedurais ----------

    /** Pedra: blocos irregulares com juntas escuras e musgo perto da base. */
    static Pixmap stonePixmap() {
        int s = 512;
        Pixmap p = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        Random rnd = new Random(7);
        int rows = 6, cols = 4;
        int bh = s / rows, bw = s / cols;
        for (int r = 0; r < rows; r++) {
            int offset = (r % 2 == 0) ? 0 : bw / 2;
            for (int c = -1; c <= cols; c++) {
                int x0 = c * bw + offset, y0 = r * bh;
                float tint = 0.78f + rnd.nextFloat() * 0.32f;
                p.setColor(0.27f, 0.25f, 0.22f, 1f);
                p.fillRectangle(x0, y0, bw, bh);
                p.setColor(0.52f * tint, 0.5f * tint, 0.46f * tint, 1f);
                p.fillRectangle(x0 + 4, y0 + 4, bw - 8, bh - 8);
                p.setColor(0.7f * tint, 0.68f * tint, 0.62f * tint, 1f);
                p.fillRectangle(x0 + 6, y0 + 6, bw - 22, 6);      // aresta clara no topo do bloco
            }
        }
        for (int i = 0; i < s * s / 6; i++) {                       // grão
            int x = rnd.nextInt(s), y = rnd.nextInt(s);
            float n = 0.86f + rnd.nextFloat() * 0.26f;
            Color c = new Color();
            Color.rgba8888ToColor(c, p.getPixel(x, y));
            p.setColor(Math.min(1f, c.r * n), Math.min(1f, c.g * n), Math.min(1f, c.b * n), 1f);
            p.drawPixel(x, y);
        }
        for (int y = s * 2 / 3; y < s; y++) {                       // musgo na parte de baixo
            float k = (y - s * 2 / 3f) / (s / 3f);
            for (int x = 0; x < s; x++) {
                if (rnd.nextFloat() < 0.35f * k) {
                    p.setColor(0.28f, 0.36f, 0.2f, 1f);
                    p.drawPixel(x, y);
                }
            }
        }
        return p;
    }

    /** Madeira: quatro tábuas com veio e frestas. */
    static Pixmap woodPixmap() {
        int s = 256;
        Pixmap p = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        Random rnd = new Random(11);
        int planks = 4, pw = s / planks;
        for (int i = 0; i < planks; i++) {
            float tint = 0.85f + rnd.nextFloat() * 0.2f;
            p.setColor(0.42f * tint, 0.27f * tint, 0.14f * tint, 1f);
            p.fillRectangle(i * pw, 0, pw, s);
            for (int k = 0; k < 14; k++) {                          // veios
                p.setColor(0.3f * tint, 0.18f * tint, 0.09f * tint, 1f);
                int x = i * pw + rnd.nextInt(pw);
                p.fillRectangle(x, 0, 2, s);
            }
            p.setColor(0.14f, 0.09f, 0.05f, 1f);
            p.fillRectangle(i * pw, 0, 3, s);                       // fresta entre tábuas
        }
        p.setColor(0.2f, 0.2f, 0.22f, 1f);                          // faixas de ferro
        p.fillRectangle(0, 56, s, 10);
        p.fillRectangle(0, 190, s, 10);
        return p;
    }

    /** Tecido vermelho com borda dourada e crista central. */
    static Pixmap clothPixmap() {
        int w = 256, h = 512;
        Pixmap p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        p.setColor(0.58f, 0.06f, 0.08f, 1f);
        p.fillRectangle(0, 0, w, h);
        p.setColor(0.86f, 0.62f, 0.18f, 1f);
        p.fillRectangle(0, 0, w, 16);
        p.fillRectangle(0, 0, 14, h);
        p.fillRectangle(w - 14, 0, 14, h);
        p.setColor(0.9f, 0.7f, 0.25f, 1f);                          // crista: losango dourado
        int cx = w / 2, cy = h / 3, r = 48;
        for (int y = -r; y <= r; y++) {
            int half = r - Math.abs(y);
            p.drawLine(cx - half, cy + y, cx + half, cy + y);
        }
        return p;
    }

    /** Brasão: escudo vermelho com borda dourada, coroa e o texto SEM LIMITES em fonte de pixels. */
    static Pixmap emblemPixmap() {
        int s = 512;
        Pixmap p = new Pixmap(s, s, Pixmap.Format.RGBA8888);
        p.setColor(0.24f, 0.22f, 0.2f, 1f);                         // fundo: pedra escura (sem transparência)
        p.fillRectangle(0, 0, s, s);
        // escudo: retângulo superior e ponta embaixo
        for (int y = 70; y < 470; y++) {
            int half = y < 300 ? 200 : (int) (200 * (470 - y) / 170f);
            p.setColor(0.86f, 0.64f, 0.22f, 1f);
            p.drawLine(s / 2 - half, y, s / 2 + half, y);
        }
        for (int y = 84; y < 456; y++) {
            int half = y < 300 ? 186 : (int) (186 * (456 - y) / 156f);
            p.setColor(0.55f, 0.05f, 0.08f, 1f);
            p.drawLine(s / 2 - half, y, s / 2 + half, y);
        }
        // coroa: base e três pontas
        p.setColor(0.95f, 0.78f, 0.3f, 1f);
        p.fillRectangle(s / 2 - 110, 22, 220, 34);
        for (int k = -1; k <= 1; k++) {
            int cx = s / 2 + k * 80;
            for (int y = 0; y < 40; y++) {
                int half = (40 - y) * 22 / 40;
                p.drawLine(cx - half, 22 - y, cx + half, 22 - y);
            }
        }
        // texto SEM / LIMITES
        drawText(p, "SEM", 3, 0.98f, 0.86f, 0.5f, 150, 130);
        drawText(p, "LIMITES", 8, 0.98f, 0.86f, 0.5f, 60, 300);
        return p;
    }

    /** Gira a imagem 90 graus no sentido horário (o mapeamento UV da face de trás deixa o texto deitado). */
    static Pixmap rotate90(Pixmap src) {
        int w = src.getWidth(), h = src.getHeight();
        Pixmap out = new Pixmap(h, w, Pixmap.Format.RGBA8888);
        Color c = new Color();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Color.rgba8888ToColor(c, src.getPixel(x, y));
                out.setColor(c);
                out.drawPixel(h - 1 - y, x);
            }
        }
        src.dispose();
        return out;
    }

    /** Fonte de pixels 5x7 (apenas as letras de SEM LIMITES). */
    private static final String[][] GLYPHS = {
            {"S", ".###.", "#...#", "#....", ".###.", "....#", "#...#", ".###."},
            {"E", "#####", "#....", "####.", "#....", "#....", "#....", "#####"},
            {"M", "#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"},
            {"L", "#....", "#....", "#....", "#....", "#....", "#....", "#####"},
            {"I", ".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."},
            {"T", "#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."},
    };

    private static void drawText(Pixmap p, String text, int scale, float r, float g, float b, int x0, int y0) {
        int x = x0;
        p.setColor(r, g, b, 1f);
        for (char ch : text.toCharArray()) {
            if (ch == ' ') {
                x += 6 * scale;
                continue;
            }
            String[] rows = null;
            for (String[] gl : GLYPHS) if (gl[0].charAt(0) == ch) rows = gl;
            if (rows == null) {
                x += 6 * scale;
                continue;
            }
            for (int gy = 0; gy < 7; gy++) {
                for (int gx = 0; gx < 5; gx++) {
                    if (rows[gy + 1].charAt(gx) == '#') {
                        p.fillRectangle(x + gx * scale, y0 + gy * scale, scale, scale);
                    }
                }
            }
            x += 6 * scale;
        }
    }

    @Override
    public void dispose() {
        for (Model m : models) m.dispose();
        models.clear();
    }
}
