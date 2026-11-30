#!/usr/bin/env python3
"""Ajusta pesos de skinning só nas regiões do ombro, pescoço e tronco que esticam na pose.

Uso:
  python3 ajuste_pesos_ombro.py <entrada.glb> <pasta de poses> <saída.glb> [limiar=1.15] [lambda=0.5] [iter=20] [anéis=2]

Método:
1. Mede, em cada vértice, o maior alongamento de aresta (aresta >= 1 cm no bind) entre as poses exportadas pelo libGDX.
2. Seleciona os vértices que esticam acima do limiar, fora das mãos e das pernas, e amplia a seleção em alguns anéis
   de vizinhança (vizinhança = triângulos do primitivo, mais vértices coincidentes de costuras entre primitivos).
3. Suaviza os pesos (média com os vizinhos) só dentro dessa região. Fora dela, nada muda.
Só os bytes de JOINTS_0 e WEIGHTS_0 dessa região são reescritos: geometria, materiais, esqueleto e demais pesos ficam
idênticos. O arquivo de entrada não é alterado.
"""
import json
import math
import os
import struct
import sys
from collections import defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import skin_deform_check as sdc  # noqa: E402

EXCLUIR_PREFIXOS = ("Hand", "Thumb", "Index", "Middle", "Ring", "Pinky", "WeaponR",
                    "UpLeg", "Leg", "Foot", "Toe", "Hips")


def excluido(nome):
    return any(p in nome for p in EXCLUIR_PREFIXOS)


def skin_point(v, mats):
    """Skinning de um vértice: soma ponderada das matrizes de osso (mesma regra do skin_deform_check)."""
    p, jj, ww = v
    out = [0.0, 0.0, 0.0]
    total = sum(ww) or 1.0
    for q in range(4):
        w = ww[q] / total
        if w <= 0:
            continue
        x, y, z = sdc.apply(mats[jj[q]], p)
        out[0] += w * x
        out[1] += w * y
        out[2] += w * z
    return tuple(out)


def main():
    if len(sys.argv) < 4:
        print(__doc__)
        sys.exit(2)
    entrada, pasta_poses, saida = sys.argv[1], Path(sys.argv[2]), sys.argv[3]
    limiar = float(sys.argv[4]) if len(sys.argv) > 4 else 1.15
    lam = float(sys.argv[5]) if len(sys.argv) > 5 else 0.5
    iters = int(sys.argv[6]) if len(sys.argv) > 6 else 20
    aneis = int(sys.argv[7]) if len(sys.argv) > 7 else 2

    data = bytearray(Path(entrada).read_bytes())
    jl = struct.unpack("<I", data[12:16])[0]
    j = json.loads(bytes(data[20:20 + jl]))
    binoff = 20 + jl + 8
    binbuf = memoryview(data)[binoff:]
    nodes = j["nodes"]
    skin = j["skins"][0]
    jn = [nodes[n].get("name", f"node{n}") for n in skin["joints"]]
    ibm = sdc.read_accessor(j, bytes(binbuf), skin["inverseBindMatrices"])
    bw = sdc.world_matrices(j)

    # --- vértices, pesos e triângulos de todos os primitivos
    verts = []       # (pos, joints, weights, prim, local_index)
    prims = []       # dados para reescrita
    tris = []
    adj = defaultdict(set)
    off = 0
    for pi, mesh in enumerate(j["meshes"]):
        for pj, prim in enumerate(mesh["primitives"]):
            ap, aj, aw = prim["attributes"]["POSITION"], prim["attributes"]["JOINTS_0"], prim["attributes"]["WEIGHTS_0"]
            pos = sdc.read_accessor(j, bytes(binbuf), ap)
            jo = sdc.read_accessor(j, bytes(binbuf), aj)
            wt = sdc.read_accessor(j, bytes(binbuf), aw)
            prims.append({"aj": aj, "aw": aw, "n": len(pos), "off": off})
            for k, (p, a, b) in enumerate(zip(pos, jo, wt)):
                verts.append((p, [int(x) for x in a], [float(x) for x in b]))
            idx = prim.get("indices")
            if idx is not None:
                ind = [t[0] for t in sdc.read_accessor(j, bytes(binbuf), idx)]
                seq = [(ind[i] + off, ind[i + 1] + off, ind[i + 2] + off) for i in range(0, len(ind), 3)]
            else:
                seq = [(i + off, i + 1 + off, i + 2 + off) for i in range(0, len(pos), 3)]
            for a, b, c in seq:
                tris.append((a, b, c))
                for u, w in ((a, b), (b, c), (c, a)):
                    adj[u].add(w)
                    adj[w].add(u)
            off += len(pos)
    n = len(verts)

    # costuras: vértices de posição coincidente em primitivos diferentes são vizinhos
    chave = defaultdict(list)
    for g, (p, _, _) in enumerate(verts):
        chave[(round(p[0], 5), round(p[1], 5), round(p[2], 5))].append(g)
    for grupo in chave.values():
        if len(grupo) > 1:
            for u in grupo:
                for w in grupo:
                    if u != w:
                        adj[u].add(w)

    # --- alongamento por vértice nas poses do libGDX
    bind_skin = [sdc.mul(bw[nm], list(ibm[k])) for k, nm in enumerate(jn)]

    def skin_all(mats):
        return [skin_point((p, jj, ww), mats) for (p, jj, ww) in verts]

    bind_pts = skin_all(bind_skin)
    stretch = [1.0] * n
    poses = sorted(pasta_poses.glob("pose-*.json"))
    for pf in poses:
        pose = json.loads(pf.read_text())
        mats = [sdc.mul(pose[nm], list(ibm[k])) for k, nm in enumerate(jn)]
        pts = skin_all(mats)
        for u in range(n):
            for w in adj[u]:
                if w <= u:
                    continue
                d0 = math.dist(bind_pts[u], bind_pts[w])
                if d0 <= 0.01:
                    continue
                r = math.dist(pts[u], pts[w]) / d0
                if r > stretch[u]:
                    stretch[u] = r
                if r > stretch[w]:
                    stretch[w] = r
    print(f"poses usadas: {len(poses)}; vértices: {n}")

    def dominante(g):
        _, jj, ww = verts[g]
        return jn[jj[max(range(4), key=lambda q: ww[q])]]

    nucleo = {g for g in range(n) if stretch[g] > limiar and not excluido(dominante(g))}
    print(f"vértices acima de {limiar}: {len(nucleo)} (maior alongamento {max(stretch):.2f})")
    regiao = set(nucleo)
    fronteira = set(nucleo)
    for _ in range(aneis):
        nova = set()
        for g in fronteira:
            for w in adj[g]:
                if w not in regiao and not excluido(dominante(w)):
                    nova.add(w)
        regiao |= nova
        fronteira = nova
    print(f"região a suavizar (com {aneis} anéis): {len(regiao)} vértices")

    # --- pesos como dicionário joint -> peso
    pesos = {g: {verts[g][1][q]: verts[g][2][q] for q in range(4) if verts[g][2][q] > 0} for g in range(n)}
    for _ in range(iters):
        novos = {}
        for g in regiao:
            acc = defaultdict(float)
            vizinhos = [w for w in adj[g] if w != g]
            for jnt, pw in pesos[g].items():
                acc[jnt] += (1 - lam) * pw
            if vizinhos:
                for w in vizinhos:
                    soma = sum(pesos[w].values()) or 1.0
                    for jnt, pw in pesos[w].items():
                        acc[jnt] += lam * (pw / soma) / len(vizinhos)
            total = sum(acc.values()) or 1.0
            novos[g] = {k: v / total for k, v in acc.items()}
        for g, d in novos.items():
            pesos[g] = d

    # --- reescreve no buffer: 4 influências por vértice, normalizadas, maiores primeiro
    alterados = 0
    for g in regiao:
        d = sorted(pesos[g].items(), key=lambda kv: -kv[1])[:4]
        total = sum(v for _, v in d) or 1.0
        d = [(k, v / total) for k, v in d]
        while len(d) < 4:
            d.append((0, 0.0))
        pi = next(i for i, pr in enumerate(prims) if pr["off"] <= g < pr["off"] + pr["n"])
        pr = prims[pi]
        local = g - pr["off"]
        ja = j["accessors"][pr["aj"]]
        wa = j["accessors"][pr["aw"]]
        bvj = j["bufferViews"][ja["bufferView"]]
        bvw = j["bufferViews"][wa["bufferView"]]
        oj = binoff + bvj.get("byteOffset", 0) + ja.get("byteOffset", 0) + local * (bvj.get("byteStride") or 8)
        ow = binoff + bvw.get("byteOffset", 0) + wa.get("byteOffset", 0) + local * (bvw.get("byteStride") or 16)
        data[oj:oj + 8] = struct.pack("<4H", *[k for k, _ in d])
        data[ow:ow + 16] = struct.pack("<4f", *[v for _, v in d])
        alterados += 1
    Path(saida).write_bytes(bytes(data))
    print(f"vértices com pesos reescritos: {alterados}; arquivo: {saida}")


if __name__ == "__main__":
    main()
