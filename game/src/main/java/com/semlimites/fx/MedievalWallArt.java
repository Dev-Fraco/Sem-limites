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
 * Visual da muralha {@link MedievalWall}: pedra, torres, merlões, bandeiras vermelhas, lanternas com luz, brasão
 * SEM LIMITES e as duas portinholas da janela.
 *
 * A geometria usa as mesmas dimensões das caixas de colisão, então o que se vê é o que bloqueia. As texturas são
 * geradas em código (sem arquivos de terceiros): pedra com juntas, madeira com tábuas, tecido vermelho com borda
 * dourada e o brasão com o texto em fonte de pixels. As portinholas são cenas separadas, com a mesma rotação que o
 * núcleo calcula ({@link WindowLeaf#angleRad()}), atualizadas a cada quadro por {@link #update()}.
 */
public final class MedievalWallArt implements Disposable {
    private static final long ATTRS = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal
            | VertexAttributes.Usage.TextureCoordinates;
    private static final float FLAG_X = 5.2f;
    private static final float LANTERN_X = 4.0f;

    private final MedievalWall wall;
    private final SceneManager sm;
    private final List<Texture> textures = new ArrayList<>();
    private final List<Model> models = new ArrayList<>();
    private final List<Scene> leafScenes = new ArrayList<>();
    private final Texture stone, wood, cloth, emblem;

    public MedievalWallArt(MedievalWall wall, SceneManager sm, Environment env) {
        this.wall = wall;
        this.sm = sm;
        stone = track(textureFrom(stonePixmap()));
        wood = track(textureFrom(woodPixmap()));
        cloth = track(textureFrom(clothPixmap()));
        emblem = track(textureFrom(rotate90(emblemPixmap())));   // o UV da face -Z gira a imagem: pré-gira
        stone.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        wood.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);

        ModelBuilder mb = new ModelBuilder();
        Material stoneMat = pbrTexture(stone, 1f, 1f);
        float cz = wall.centerZ(), cx = wall.centerX();

        // corpo da muralha e torres
        for (MedievalWall.Box b : wall.solids()) {
            if (b.sy() == MedievalWall.TOWER_H_M) {
                Model m = mb.createCylinder(b.sx(), b.sy(), b.sz(), 14, pbrTexture(stone, 1f, 2f), ATTRS);
                track(m);
                sm.addScene(new Scene(new ModelInstance(m, b.x(), b.y(), b.z())));
            } else {
                Material mat = pbrTexture(stone, Math.max(1f, b.sx() / 1.5f), Math.max(1f, b.sy() / 1.5f));
                addBox(mb, mat, b.x(), b.y(), b.z(), b.sx(), b.sy(), b.sz());
            }
        }

        // merlões no topo (um modelo, várias cenas)
        Model merlon = track(mb.createBox(0.6f, 0.7f, MedievalWall.DEPTH_M + 0.05f, stoneMat, ATTRS));
        for (float x = -MedievalWall.LENGTH_M / 2f + 0.9f; x <= MedievalWall.LENGTH_M / 2f - 0.9f; x += 1.2f) {
            sm.addScene(new Scene(new ModelInstance(merlon, cx + x, MedievalWall.HEIGHT_M + 0.35f, cz)));
        }

        // bandeiras vermelhas com borda dourada e haste, nos dois lados da janela (frente, lado +Z)
        float frontZ = cz - MedievalWall.DEPTH_M / 2f;                // face da frente: -Z, a que vê quem chega
        Material goldMat = gold();
        for (int side = -1; side <= 1; side += 2) {
            float x = cx + side * FLAG_X;
            addBox(mb, pbrTexture(cloth, 1f, 1f), x, 3.1f, frontZ - 0.22f, 1.1f, 2.2f, 0.06f);
            addBox(mb, goldMat, x, 4.25f, frontZ - 0.22f, 1.3f, 0.08f, 0.1f);
            addBox(mb, goldMat, x, 3.1f, frontZ - 0.22f, 0.08f, 2.3f, 0.08f);
        }

        // brasão SEM LIMITES: no alto da verga e no peitoril (mesma textura)
        addBox(mb, pbrTexture(emblem, 1f, 1f), cx, 4.25f, frontZ - 0.04f, 1.6f, 1.6f, 0.08f);
        addBox(mb, pbrTexture(emblem, 1f, 1f), cx, 0.8f, frontZ - 0.04f, 1.6f, 1.4f, 0.08f);

        // lanternas: pequena peça brilhante e luz pontual (duas, o máximo que o sombreador aceita com folga)
        Material lanternMat = pbrColor(1f, 0.82f, 0.42f, 0.3f, 0f);
        for (int side = -1; side <= 1; side += 2) {
            float x = cx + side * LANTERN_X;
            float y = 2.6f;
            float z = frontZ - 0.15f;
            addBox(mb, lanternMat, x, y, z, 0.28f, 0.42f, 0.28f);
            addBox(mb, gold(), x, y + 0.3f, z, 0.36f, 0.06f, 0.36f);
            env.add(new PointLight().set(1f, 0.72f, 0.38f, x, y + 0.1f, z - 0.5f, 3.5f));
        }

        // portinholas: cada folha é uma cena com a própria transformação
        for (WindowLeaf leaf : wall.leaves()) {
            Model leafModel = buildLeafModel(mb, leaf);
            Scene s = new Scene(new ModelInstance(leafModel));
            sm.addScene(s);
            leafScenes.add(s);
        }
        sync();
    }

    /** Aplica a abertura atual de cada portinhola às cenas. Chamar a cada quadro. */
    public void update() {
        sync();
    }

    private void sync() {
        List<WindowLeaf> leaves = wall.leaves();
        for (int i = 0; i < leaves.size(); i++) {
            WindowLeaf l = leaves.get(i);
            float deg = (float) Math.toDegrees(l.angleRad());
            Matrix4 t = leafScenes.get(i).modelInstance.transform;
            t.setToTranslation(l.hingeX(), l.bottomY(), l.hingeZ()).rotate(Vector3.Y, deg);
        }
    }

    /** Modelo de uma folha de madeira, com as tiras de ferro, na frame da dobradiça (base, x = 0). */
    private Model buildLeafModel(ModelBuilder mb, WindowLeaf leaf) {
        float w = leaf.width(), h = leaf.height(), t = leaf.thickness(), d = leaf.dirX();
        mb.begin();
        mb.part("madeira", GL20.GL_TRIANGLES, ATTRS, pbrTexture(wood, Math.max(1f, w / 0.9f), Math.max(1f, h / 1.2f)))
                .box(d * w / 2f, h / 2f, 0f, w, h, t);
        Material iron = pbrColor(0.18f, 0.18f, 0.2f, 0.7f, 0.35f);
        for (float fy : new float[]{0.28f, 0.72f}) {
            for (float side : new float[]{-1f, 1f}) {
                mb.part("ferro", GL20.GL_TRIANGLES, ATTRS, iron)
                        .box(d * w / 2f, h * fy, side * (t / 2f + 0.012f), w * 0.94f, 0.07f, 0.03f);
            }
        }
        // maçaneta
        mb.part("ferro", GL20.GL_TRIANGLES, ATTRS, iron)
                .box(d * w * 0.8f, h * 0.5f, t / 2f + 0.05f, 0.08f, 0.08f, 0.1f);
        Model m = mb.end();
        models.add(m);
        return m;
    }

    private void addBox(ModelBuilder mb, Material mat, float x, float y, float z, float sx, float sy, float sz) {
        Model m = track(mb.createBox(sx, sy, sz, mat, ATTRS));
        sm.addScene(new Scene(new ModelInstance(m, x, y, z)));
    }

    private Material gold() {
        return pbrColor(0.85f, 0.62f, 0.2f, 0.35f, 0.85f);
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

    private Texture track(Texture t) {
        textures.add(t);
        return t;
    }

    private Model track(Model m) {
        models.add(m);
        return m;
    }

    private static Texture textureFrom(Pixmap p) {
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
        for (Texture t : textures) t.dispose();
        for (Model m : models) m.dispose();
        textures.clear();
        models.clear();
    }
}
