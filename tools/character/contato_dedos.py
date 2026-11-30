#!/usr/bin/env python3
"""Distância, em cm, de cada ponta de dedo até a SUPERFÍCIE do fuzil (triângulos), em poses exportadas pelo libGDX.

Uso: python3 contato_dedos.py <modelo.glb> <pasta de poses>

Os vértices do fuzil são os primitivos de material metálico (100% no osso WeaponR). A distância é ponto–triângulo,
mínima sobre todos os triângulos, para não superestimar o contato como faria a distância até vértices esparsos.
"""
import json
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import skin_deform_check as sdc  # noqa: E402


def ponto_triangulo(p, a, b, c):
    ab = [b[i] - a[i] for i in range(3)]
    ac = [c[i] - a[i] for i in range(3)]
    ap = [p[i] - a[i] for i in range(3)]
    d1 = sum(ab[i] * ap[i] for i in range(3))
    d2 = sum(ac[i] * ap[i] for i in range(3))
    if d1 <= 0 and d2 <= 0:
        return math.dist(p, a)
    bp = [p[i] - b[i] for i in range(3)]
    d3 = sum(ab[i] * bp[i] for i in range(3))
    d4 = sum(ac[i] * bp[i] for i in range(3))
    if d3 >= 0 and d4 <= d3:
        return math.dist(p, b)
    vc = d1 * d4 - d3 * d2
    if vc <= 0 and d1 >= 0 and d3 <= 0:
        v = d1 / (d1 - d3)
        return math.dist(p, [a[i] + v * ab[i] for i in range(3)])
    cp = [p[i] - c[i] for i in range(3)]
    d5 = sum(ab[i] * cp[i] for i in range(3))
    d6 = sum(ac[i] * cp[i] for i in range(3))
    if d6 >= 0 and d5 <= d6:
        return math.dist(p, c)
    vb = d5 * d2 - d1 * d6
    if vb <= 0 and d2 >= 0 and d6 <= 0:
        w = d2 / (d2 - d6)
        return math.dist(p, [a[i] + w * ac[i] for i in range(3)])
    va = d3 * d6 - d5 * d4
    if va <= 0 and (d4 - d3) >= 0 and (d5 - d6) >= 0:
        w = (d4 - d3) / ((d4 - d3) + (d5 - d6))
        return math.dist(p, [b[i] + w * (c[i] - b[i]) for i in range(3)])
    denom = 1.0 / (va + vb + vc)
    v = vb * denom
    w = vc * denom
    return math.dist(p, [a[i] + ab[i] * v + ac[i] * w for i in range(3)])


def main():
    glb, pasta = sys.argv[1], Path(sys.argv[2])
    j, binbuf = sdc.read_glb(glb)
    nodes = j["nodes"]
    skin = j["skins"][0]
    jn = [nodes[n].get("name", f"node{n}") for n in skin["joints"]]
    ibm = sdc.read_accessor(j, binbuf, skin["inverseBindMatrices"])
    mnames = [m.get("name") for m in j["materials"]]
    wi = jn.index("WeaponR")
    tris = []
    for mesh in j["meshes"]:
        for prim in mesh["primitives"]:
            if mnames[prim["material"]] not in ("Gunmetal", "Gunmetal.001", "Polymer"):
                continue
            pos = sdc.read_accessor(j, binbuf, prim["attributes"]["POSITION"])
            idx = prim.get("indices")
            ind = [t[0] for t in sdc.read_accessor(j, binbuf, idx)] if idx is not None else list(range(len(pos)))
            for i in range(0, len(ind), 3):
                tris.append((pos[ind[i]], pos[ind[i + 1]], pos[ind[i + 2]]))
    print(f"triângulos do fuzil: {len(tris)}")
    for pf in sorted(pasta.glob("pose-*.json")):
        pose = json.loads(pf.read_text())
        m = sdc.mul(pose["WeaponR"], list(ibm[wi]))
        # triângulos do fuzil na pose (skinning 100% no WeaponR)
        pts = [[sdc.apply(m, v) for v in t] for t in tris]
        out = []
        for lado in ("Right", "Left"):
            for dedo in ("Index", "Middle", "Ring", "Pinky", "Thumb"):
                tip = pose[f"{lado}Hand{dedo}4"][12:15]
                d = min(ponto_triangulo(tip, *t) for t in pts)
                out.append(f"{lado[0]}{dedo[:2]}={d * 100:.1f}")
        print(f"{pf.name[5:-5]:22s} " + " ".join(out) + " cm")


if __name__ == "__main__":
    main()
