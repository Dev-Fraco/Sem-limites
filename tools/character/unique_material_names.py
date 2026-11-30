#!/usr/bin/env python3
"""
Torna únicos os nomes dos materiais de um GLB.

Motivo: o gdx-gltf usa o nome do material como id; o libGDX guarda materiais por id, então materiais com o mesmo
nome colapsam (36 no GLTF viram 33 no libGDX). Os pares do Ara são cópias idênticas, mas o colapso é um erro de
carregamento. Renomeia só as repetições (acrescenta ".001", ".002"...). Nada mais é alterado.

Uso: python3 unique_material_names.py entrada.glb saida.glb
"""
import collections
import sys

sys.path.insert(0, __file__.rsplit('/', 1)[0])
from optimize_glb import read, write  # noqa: E402


def make_unique(names):
    seen = collections.Counter()
    out = []
    used = set(names)
    for n in names:
        if seen[n] == 0:
            out.append(n)
        else:
            k = seen[n]
            cand = f'{n}.{k:03d}'
            while cand in used:
                k += 1
                cand = f'{n}.{k:03d}'
            used.add(cand)
            out.append(cand)
        seen[n] += 1
    return out


if __name__ == '__main__':
    src, dst = sys.argv[1], sys.argv[2]
    gl, b = read(src)
    names = [m.get('name', '') for m in gl['materials']]
    new = make_unique(names)
    changed = [(a, c) for a, c in zip(names, new) if a != c]
    for m, n in zip(gl['materials'], new):
        m['name'] = n
    write(dst, gl, b)
    print(f'materiais: {len(names)}, renomeados: {len(changed)}')
    for a, c in changed:
        print(f'  {a!r} -> {c!r}')
