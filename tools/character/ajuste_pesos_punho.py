#!/usr/bin/env python3
"""Suaviza os pesos de skinning só na faixa de transição entre antebraço e mão (punho).

Uso:
  python3 ajuste_pesos_punho.py <entrada.glb> <saída.glb> [anéis=2] [lambda=0.5] [iter=20]

Parâmetros aprovados para o v4-punho: anéis=2, lambda=0.5, iter=20.

Região: vértices com peso misto de um osso de antebraço e de um osso de mão (zona de transição do punho), mais
`anéis` anéis de vizinhança (triângulos do primitivo e vértices coincidentes de costuras). Dedos, palma, braço,
tronco e pernas não são tocados, porque fora dessa faixa nenhum peso muda. Só os bytes de JOINTS_0 e WEIGHTS_0 dos
vértices da região são reescritos; a geometria e o resto do arquivo ficam idênticos. A entrada não é alterada.
"""
import json
import struct
import sys
from collections import defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import skin_deform_check as sdc  # noqa: E402


def main():
    if len(sys.argv) < 3:
        print(__doc__)
        sys.exit(2)
    entrada, saida = sys.argv[1], sys.argv[2]
    aneis = int(sys.argv[3]) if len(sys.argv) > 3 else 2
    lam = float(sys.argv[4]) if len(sys.argv) > 4 else 0.5
    iters = int(sys.argv[5]) if len(sys.argv) > 5 else 20

    data = bytearray(Path(entrada).read_bytes())
    jl = struct.unpack("<I", data[12:16])[0]
    j = json.loads(bytes(data[20:20 + jl]))
    binoff = 20 + jl + 8
    bb = bytes(data[binoff:])
    jn = [j["nodes"][n].get("name", f"node{n}") for n in j["skins"][0]["joints"]]

    verts, tris, prims = [], [], []
    adj = defaultdict(set)
    off = 0
    for mesh in j["meshes"]:
        for prim in mesh["primitives"]:
            pos = sdc.read_accessor(j, bb, prim["attributes"]["POSITION"])
            jo = sdc.read_accessor(j, bb, prim["attributes"]["JOINTS_0"])
            wt = sdc.read_accessor(j, bb, prim["attributes"]["WEIGHTS_0"])
            prims.append((prim["attributes"]["JOINTS_0"], prim["attributes"]["WEIGHTS_0"], len(pos), off))
            for p, a, b in zip(pos, jo, wt):
                verts.append((p, [int(x) for x in a], [float(x) for x in b]))
            idx = prim.get("indices")
            ind = [t[0] for t in sdc.read_accessor(j, bb, idx)] if idx is not None else list(range(len(pos)))
            for i in range(0, len(ind), 3):
                a, b, c = ind[i] + off, ind[i + 1] + off, ind[i + 2] + off
                tris.append((a, b, c))
                for u, w in ((a, b), (b, c), (c, a)):
                    adj[u].add(w)
                    adj[w].add(u)
            off += len(pos)
    chave = defaultdict(list)
    for g, (p, _, _) in enumerate(verts):
        chave[tuple(round(x, 5) for x in p)].append(g)
    for grupo in chave.values():
        for u in grupo:
            for w in grupo:
                if u != w:
                    adj[u].add(w)

    def misto_antebraco_mao(v):
        nomes = [jn[v[1][q]] for q in range(4) if v[2][q] > 0.02]
        return any("ForeArm" in x for x in nomes) and any("Hand" in x for x in nomes)

    regiao = {g for g, v in enumerate(verts) if misto_antebraco_mao(v)}
    fronteira = set(regiao)
    for _ in range(aneis):
        nova = {w for g in fronteira for w in adj[g] if w not in regiao}
        regiao |= nova
        fronteira = nova
    print(f"vértices na zona do punho: {len(regiao)}")

    pesos = {g: {verts[g][1][q]: verts[g][2][q] for q in range(4) if verts[g][2][q] > 0} for g in range(len(verts))}
    for _ in range(iters):
        novos = {}
        for g in regiao:
            acc = defaultdict(float)
            for jnt, pw in pesos[g].items():
                acc[jnt] += (1 - lam) * pw
            viz = [w for w in adj[g] if w != g]
            for w in viz:
                soma = sum(pesos[w].values()) or 1.0
                for jnt, pw in pesos[w].items():
                    acc[jnt] += lam * (pw / soma) / len(viz)
            tot = sum(acc.values()) or 1.0
            novos[g] = {k: v / tot for k, v in acc.items()}
        pesos.update(novos)

    for g in regiao:
        d = sorted(pesos[g].items(), key=lambda kv: -kv[1])[:4]
        tot = sum(v for _, v in d) or 1.0
        d = [(k, v / tot) for k, v in d]
        while len(d) < 4:
            d.append((0, 0.0))
        jattr, wattr, n, o = next(p for p in prims if p[3] <= g < p[3] + p[2])
        loc = g - o
        ja, wa = j["accessors"][jattr], j["accessors"][wattr]
        bvj, bvw = j["bufferViews"][ja["bufferView"]], j["bufferViews"][wa["bufferView"]]
        oj = binoff + bvj.get("byteOffset", 0) + ja.get("byteOffset", 0) + loc * (bvj.get("byteStride") or 8)
        ow = binoff + bvw.get("byteOffset", 0) + wa.get("byteOffset", 0) + loc * (bvw.get("byteStride") or 16)
        data[oj:oj + 8] = struct.pack("<4H", *[k for k, _ in d])
        data[ow:ow + 16] = struct.pack("<4f", *[v for _, v in d])
    Path(saida).write_bytes(bytes(data))
    print(f"gravado: {saida}")


if __name__ == "__main__":
    main()
