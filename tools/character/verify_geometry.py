#!/usr/bin/env python3
"""Verifica que duas versões de um GLB têm a mesma geometria (triângulos em posições 3D, com tolerância)."""
import sys
sys.path.insert(0, __file__.rsplit('/', 1)[0])
import glb_inspect as g  # noqa: E402
from optimize_glb import read  # noqa: E402


def triangles(path):
    gl, b = read(path)
    tris = []
    for m in gl['meshes']:
        for p in m['primitives']:
            pos, _ = g.read_accessor(gl, b, p['attributes']['POSITION'])
            if 'indices' in p:
                idx, _ = g.read_accessor(gl, b, p['indices'])
                flat = [i[0] for i in idx]
            else:
                flat = list(range(len(pos)))
            for k in range(0, len(flat) - 2, 3):
                t = tuple(sorted(tuple(round(c, 4) for c in pos[flat[k + j]]) for j in range(3)))
                tris.append(t)
    return sorted(tris)


if __name__ == '__main__':
    a, b = triangles(sys.argv[1]), triangles(sys.argv[2])
    same = a == b
    print(f'triângulos: {len(a)} vs {len(b)} -> geometria {"IDÊNTICA" if same else "DIFERENTE"}')
    sys.exit(0 if same else 1)
