#!/usr/bin/env python3
"""Mede deformação de malha do personagem em poses exportadas pelo libGDX.

Uso: python3 skin_deform_check.py <modelo.glb> <pasta com pose-*.json>

Aplica a skinning do GLB (pesos JOINTS_0/WEIGHTS_0 e inverseBindMatrices) com as matrizes globais de cada
osso exportadas pelo libGDX (CharacterRig.dumpGlobals). Compara com a malha em pose de bind (o próprio GLB).

Métricas por região (mão, antebraço, braço, tronco):
- razão de alongamento: comprimento de aresta na pose / comprimento na malha original (mediana e p95);
- escala da região: tamanho da caixa da região na pose / na malha original.
Escala de osso: comprimento das colunas da matriz global (deve ser 1,0 para todos os ossos).
"""
import json
import math
import struct
import sys
from pathlib import Path

REGIONS = {
    "mao": lambda n: "Hand" in n,
    "antebraco": lambda n: n in ("LeftForeArm", "RightForeArm"),
    "braco": lambda n: n in ("LeftArm", "RightArm"),
    "tronco": lambda n: n in ("Hips", "Spine", "Spine1", "Spine2"),
}


def read_glb(path):
    b = Path(path).read_bytes()
    jl = struct.unpack("<I", b[12:16])[0]
    j = json.loads(b[20:20 + jl])
    binbuf = b[20 + jl + 8:]
    return j, binbuf


def read_accessor(j, binbuf, idx):
    a = j["accessors"][idx]
    bv = j["bufferViews"][a["bufferView"]]
    off = bv.get("byteOffset", 0) + a.get("byteOffset", 0)
    comp = {5126: "f", 5123: "H", 5121: "B"}[a["componentType"]]
    nc = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}[a["type"]]
    stride = bv.get("byteStride") or struct.calcsize(comp) * nc
    fmt = "<" + comp * nc
    return [struct.unpack_from(fmt, binbuf, off + i * stride) for i in range(a["count"])]


def trs_matrix(node):
    if "matrix" in node:
        m = node["matrix"]
        return [m[k] for k in range(16)]  # já column-major
    t = node.get("translation", [0, 0, 0])
    x, y, z, w = node.get("rotation", [0, 0, 0, 1])
    s = node.get("scale", [1, 1, 1])
    r = [
        [1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
        [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
        [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)],
    ]
    # coluna-major: col_c = r[:,c] * s[c]
    cols = []
    for c in range(3):
        cols.append([r[0][c] * s[c], r[1][c] * s[c], r[2][c] * s[c]])
    return [cols[0][0], cols[0][1], cols[0][2], 0, cols[1][0], cols[1][1], cols[1][2], 0,
            cols[2][0], cols[2][1], cols[2][2], 0, t[0], t[1], t[2], 1]


def mul(a, b):
    """Produto de matrizes 4x4 column-major (a*b)."""
    out = [0.0] * 16
    for c in range(4):
        for r in range(4):
            out[c * 4 + r] = sum(a[k * 4 + r] * b[c * 4 + k] for k in range(4))
    return out


def apply(m, v):
    x, y, z = v
    return (m[0] * x + m[4] * y + m[8] * z + m[12],
            m[1] * x + m[5] * y + m[9] * z + m[13],
            m[2] * x + m[6] * y + m[10] * z + m[14])


def world_matrices(j):
    nodes = j["nodes"]
    parent = {}
    for i, n in enumerate(nodes):
        for c in n.get("children", []):
            parent[c] = i
    cache = {}

    def world(i):
        if i in cache:
            return cache[i]
        m = trs_matrix(nodes[i])
        if i in parent:
            m = mul(world(parent[i]), m)
        cache[i] = m
        return m

    return {nodes[i].get("name", f"node{i}"): world(i) for i in range(len(nodes))}


def column_lengths(m):
    return [math.sqrt(sum(m[c * 4 + r] ** 2 for r in range(3))) for c in range(3)]


def main():
    glb, pose_dir = sys.argv[1], Path(sys.argv[2])
    j, binbuf = read_glb(glb)
    nodes = j["nodes"]
    skin = j["skins"][0]
    joint_nodes = skin["joints"]
    joint_names = [nodes[n].get("name", f"node{n}") for n in joint_nodes]
    ibm = read_accessor(j, binbuf, skin["inverseBindMatrices"]) if "inverseBindMatrices" in skin else None

    bind_world = world_matrices(j)
    bind_skin = []
    for k, name in enumerate(joint_names):
        ib = list(ibm[k]) if ibm else [1 if c % 5 == 0 else 0 for c in range(16)]
        bind_skin.append(mul(bind_world[name], ib))

    # vértices e pesos
    # vértices de todos os primitivos (índices globais); triângulos com índices locais de cada primitivo
    verts, edges_src = [], []
    for mesh in j["meshes"]:
        for prim in mesh["primitives"]:
            pos = read_accessor(j, binbuf, prim["attributes"]["POSITION"])
            jo = read_accessor(j, binbuf, prim["attributes"]["JOINTS_0"])
            wt = read_accessor(j, binbuf, prim["attributes"]["WEIGHTS_0"])
            off = len(verts)
            for p, jj, ww in zip(pos, jo, wt):
                verts.append((p, jj, ww))
            idx = prim.get("indices")
            if idx is not None:
                ind = [t[0] for t in read_accessor(j, binbuf, idx)]
                for i in range(0, len(ind), 3):
                    edges_src.append((off + ind[i], off + ind[i + 1], off + ind[i + 2]))
            else:
                for i in range(0, len(pos), 3):
                    edges_src.append((off + i, off + i + 1, off + i + 2))

    def dominant_joint(jj, ww):
        k = max(range(4), key=lambda q: ww[q])
        return joint_names[jj[k]]

    def skin_point(v, skin_mats):
        p, jj, ww = v
        out = [0.0, 0.0, 0.0]
        total = sum(ww) or 1.0
        for q in range(4):
            w = ww[q] / total
            if w <= 0:
                continue
            x, y, z = apply(skin_mats[jj[q]], p)
            out[0] += w * x
            out[1] += w * y
            out[2] += w * z
        return tuple(out)

    bind_pts = [skin_point(v, bind_skin) for v in verts]
    orig_pts = [v[0] for v in verts]
    max_err = max(math.dist(a, b) for a, b in zip(bind_pts, orig_pts))
    print(f"sanidade: skinning em bind reproduz a malha original, erro máximo = {max_err:.6f} m")

    region_of = []
    for v in verts:
        name = dominant_joint(v[1], v[2])
        reg = "outro"
        for rname, fn in REGIONS.items():
            if fn(name):
                reg = rname
                break
        region_of.append(reg)

    for pf in sorted(pose_dir.glob("pose-*.json")):
        pose = json.loads(pf.read_text())
        # escala dos ossos: colunas da matriz global devem ser 1
        worst_scale = max(
            (abs(l - 1.0), name)
            for name, m in pose.items()
            for l in column_lengths(m)
        )
        pose_skin = []
        for k, name in enumerate(joint_names):
            ib = list(ibm[k]) if ibm else [1 if c % 5 == 0 else 0 for c in range(16)]
            pose_skin.append(mul(pose[name], ib))
        pose_pts = [skin_point(v, pose_skin) for v in verts]

        print(f"\n== {pf.name}")
        print(f"   maior desvio de escala de osso: {worst_scale[0]:.6f} ({worst_scale[1]})")
        for rname in list(REGIONS) + ["outro"]:
            ratios = []
            bp, pp = [], []
            for a, b, c in edges_src:
                if region_of[a] != rname or region_of[b] != rname or region_of[c] != rname:
                    continue
                for u, w in ((a, b), (b, c), (c, a)):
                    d0 = math.dist(bind_pts[u], bind_pts[w])
                    d1 = math.dist(pose_pts[u], pose_pts[w])
                    # arestas com menos de 1 cm no bind são costuras duplicadas: a razão não tem sentido
                    if d0 > 0.01:
                        ratios.append(d1 / d0)
            for i in range(len(verts)):
                if region_of[i] == rname:
                    bp.append(bind_pts[i])
                    pp.append(pose_pts[i])
            if not ratios or not bp:
                continue
            ratios.sort()
            med = ratios[len(ratios) // 2]
            p95 = ratios[int(len(ratios) * 0.95)]
            def box(pts):
                return [max(p[k] for p in pts) - min(p[k] for p in pts) for k in range(3)]
            bb, pb = box(bp), box(pp)
            size_ratio = math.prod(pb) / math.prod(bb) if math.prod(bb) > 0 else float("nan")
            print(f"   {rname:10s} alongamento mediana={med:.3f} p95={p95:.3f} | caixa x{size_ratio:.3f} "
                  f"(bind {bb[0]:.3f}x{bb[1]:.3f}x{bb[2]:.3f} m)")


if __name__ == "__main__":
    main()
