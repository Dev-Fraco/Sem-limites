#!/usr/bin/env python3
"""
Remove vértices que nenhum triângulo usa (sem alterar a geometria, o esqueleto nem as animações).

Para cada primitiva indexada: mantém só os vértices referenciados pelos índices, renumera os índices e
recorta cada atributo (POSITION, NORMAL, TEXCOORD_n, JOINTS_0, WEIGHTS_0, TANGENT...). Accessors e
bufferViews que deixam de ser usados são descartados e os índices são renumerados em todo o arquivo.
"""
import struct
import sys

sys.path.insert(0, __file__.rsplit('/', 1)[0])
from optimize_glb import read, write  # noqa: E402

COMP = {5120: 'b', 5121: 'B', 5122: 'h', 5123: 'H', 5125: 'I', 5126: 'f'}
NCOMP = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4, 'MAT2': 4, 'MAT3': 9, 'MAT4': 16}


def acc_values(gltf, binary, idx):
    acc = gltf['accessors'][idx]
    n = NCOMP[acc['type']]
    fmt, size = COMP[acc['componentType']], struct.calcsize(COMP[acc['componentType']])
    bv = gltf['bufferViews'][acc['bufferView']]
    base = bv.get('byteOffset', 0) + acc.get('byteOffset', 0)
    stride = bv.get('byteStride', n * size)
    return [struct.unpack_from('<' + fmt * n, binary, base + i * stride) for i in range(acc['count'])], acc


def pack(vals, comp, ncomp):
    fmt = COMP[comp]
    return b''.join(struct.pack('<' + fmt * ncomp, *v) for v in vals)


def compact(src, dst):
    gltf, binary = read(src)
    # 1) triângulos antes (para verificação)
    stats = []
    new_bins = []           # blocos novos de dados (para cada accessor novo)
    new_accessors = []      # accessors novos (substituem os antigos nas primitivas)
    prim_remap = {}
    for m in gltf['meshes']:
        for p in m['primitives']:
            if 'indices' not in p:
                continue
            idx_vals, idx_acc = acc_values(gltf, binary, p['indices'])
            idx = [v[0] for v in idx_vals]
            used = sorted(set(idx))
            remap = {old: new for new, old in enumerate(used)}
            n_before = gltf['accessors'][p['attributes']['POSITION']]['count']
            stats.append((n_before, len(used)))
            # novos índices
            ctype = 5125 if len(used) > 65535 else 5123
            fmt = 'I' if ctype == 5125 else 'H'
            new_idx_bin = struct.pack('<%d%s' % (len(idx), fmt), *[remap[i] for i in idx])
            new_bins.append(('idx', new_idx_bin))
            new_accessors.append({'componentType': ctype, 'count': len(idx), 'type': 'SCALAR',
                                  '_bin': len(new_bins) - 1})
            p['indices'] = ('NEW', len(new_accessors) - 1)
            # atributos recortados
            for name, aidx in list(p['attributes'].items()):
                vals, acc = acc_values(gltf, binary, aidx)
                cut = [vals[u] for u in used]
                data = pack(cut, acc['componentType'], NCOMP[acc['type']])
                new_bins.append(('attr', data))
                na = {'componentType': acc['componentType'], 'count': len(cut), 'type': acc['type'],
                      '_bin': len(new_bins) - 1}
                if name == 'POSITION':
                    na['min'] = [min(c[k] for c in cut) for k in range(3)]
                    na['max'] = [max(c[k] for c in cut) for k in range(3)]
                new_accessors.append(na)
                p['attributes'][name] = ('NEW', len(new_accessors) - 1)
    # 2) reconstrói: accessors antigos usados por skins/animações/primitivas não-indexadas são preservados
    old_count = len(gltf['accessors'])
    keep_old = set()
    for s in gltf.get('skins', []):
        if 'inverseBindMatrices' in s:
            keep_old.add(s['inverseBindMatrices'])
    for a in gltf.get('animations', []):
        for s in a.get('samplers', []):
            keep_old.add(s['input'])
            keep_old.add(s['output'])
    for m in gltf['meshes']:
        for p in m['primitives']:
            for v in list(p.get('attributes', {}).values()) + ([p['indices']] if 'indices' in p and isinstance(p['indices'], int) else []):
                if isinstance(v, int):
                    keep_old.add(v)
    # bufferViews novos: um por bloco novo
    base_views = []
    binary_out = bytearray()
    old_views = gltf['bufferViews']
    kept_views_map = {}
    # mantém bufferViews antigos referenciados por accessors antigos que sobrevivem
    surviving = sorted(keep_old)
    for ai in surviving:
        bvi = gltf['accessors'][ai]['bufferView']
        if bvi not in kept_views_map:
            bv = dict(old_views[bvi])
            off = bv.get('byteOffset', 0)
            data = binary[off: off + bv['byteLength']]
            pad = (-len(binary_out)) % 4
            binary_out += b'\x00' * pad
            bv['byteOffset'] = len(binary_out)
            binary_out += data
            kept_views_map[bvi] = len(base_views)
            base_views.append(bv)
    # imagens: bufferViews de imagens também são preservados
    for im in gltf.get('images', []):
        if 'bufferView' in im and im['bufferView'] not in kept_views_map:
            bvi = im['bufferView']
            bv = dict(old_views[bvi])
            off = bv.get('byteOffset', 0)
            data = binary[off: off + bv['byteLength']]
            pad = (-len(binary_out)) % 4
            binary_out += b'\x00' * pad
            bv['byteOffset'] = len(binary_out)
            binary_out += data
            kept_views_map[bvi] = len(base_views)
            base_views.append(bv)
    acc_map = {}
    new_accessor_list = []
    for ai in surviving:
        a = dict(gltf['accessors'][ai])
        a['bufferView'] = kept_views_map[a['bufferView']]
        acc_map[ai] = len(new_accessor_list)
        new_accessor_list.append(a)
    # blocos novos
    new_view_index = {}
    for k, (kind, data) in enumerate(new_bins):
        pad = (-len(binary_out)) % 4
        binary_out += b'\x00' * pad
        view = {'buffer': 0, 'byteOffset': len(binary_out), 'byteLength': len(data)}
        binary_out += data
        new_view_index[k] = len(base_views)
        base_views.append(view)
    base_acc_offset = len(new_accessor_list)
    for na in new_accessors:
        blk = na.pop('_bin')
        a = dict(na)
        a['bufferView'] = new_view_index[blk]
        new_accessor_list.append(a)
    # resolve referências 'NEW'
    def fix(ref):
        if isinstance(ref, tuple) and ref[0] == 'NEW':
            return base_acc_offset + ref[1]
        return acc_map[ref]
    for m in gltf['meshes']:
        for p in m['primitives']:
            if 'indices' in p:
                p['indices'] = fix(p['indices'])
            p['attributes'] = {k: fix(v) for k, v in p['attributes'].items()}
    for s in gltf.get('skins', []):
        if 'inverseBindMatrices' in s:
            s['inverseBindMatrices'] = acc_map[s['inverseBindMatrices']]
    for a in gltf.get('animations', []):
        for s in a.get('samplers', []):
            s['input'] = acc_map[s['input']]
            s['output'] = acc_map[s['output']]
    gltf['accessors'] = new_accessor_list
    gltf['bufferViews'] = base_views
    for im in gltf.get('images', []):
        if 'bufferView' in im:
            im['bufferView'] = kept_views_map[im['bufferView']]
    gltf['buffers'][0]['byteLength'] = len(binary_out)
    write(dst, gltf, bytes(binary_out))
    return stats


if __name__ == '__main__':
    src, dst = sys.argv[1], sys.argv[2]
    st = compact(src, dst)
    before = sum(a for a, _ in st)
    after = sum(b for _, b in st)
    print(f'vértices: {before} -> {after} ({after / before * 100:.1f}%) em {len(st)} primitivas')
