#!/usr/bin/env python3
"""
Inspeção de personagens GLB antes da aprovação. Só biblioteca padrão.

Mede o que decide a aprovação: escala (metros), malha (triângulos, vértices), esqueleto (ossos humanoides,
dedos, hierarquia), pesos de skinning (no máximo 4 influências por vértice, pesos somando 1), animações e
materiais/texturas (resolução e tipo). Não substitui a análise visual: use preview/ para ver o modelo.

Uso:
    python3 glb_inspect.py personagem.glb [--json saida.json]

Código de saída: 0 se o rig humanoide está completo e o skinning é válido; 1 caso contrário.
"""
import json
import math
import re
import struct
import sys

COMP = {5120: ('b', 1), 5121: ('B', 1), 5122: ('h', 2), 5123: ('H', 2), 5125: ('I', 4), 5126: ('f', 4)}
NCOMP = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4, 'MAT2': 4, 'MAT3': 9, 'MAT4': 16}

# Ossos obrigatórios para um humanoide jogável. Cada entrada: nome lógico -> padrões (minúsculas)
REQUIRED = {
    'quadril': ['hips', 'pelvis'],
    'coluna': ['spine'],
    'cabeca': ['head'],
    'pescoco': ['neck'],
}
SIDED = {
    'braco': ['arm'],           # braço (sem 'fore')
    'antebraco': ['forearm', 'lowerarm'],
    'mao': ['hand'],
    'coxa': ['upleg', 'thigh', 'upperleg'],
    'perna': ['leg', 'shin', 'calf'],
    'pe': ['foot'],
}
FINGER_WORDS = ['thumb', 'index', 'middle', 'ring', 'pinky', 'little', 'finger']


class GlbError(Exception):
    pass


def read_gltf_json(path):
    """glTF em JSON com buffers externos (.bin) ou embutidos em base64. Junta o primeiro buffer."""
    import base64
    import os
    with open(path, 'r', encoding='utf-8') as f:
        gltf = json.load(f)
    binary = b''
    for buf in gltf.get('buffers', []):
        uri = buf.get('uri', '')
        if uri.startswith('data:'):
            binary += base64.b64decode(uri.split(',', 1)[1])
        elif uri:
            with open(os.path.join(os.path.dirname(path), uri), 'rb') as f:
                binary += f.read()
        break
    return gltf, binary


def read_glb(path):
    if path.lower().endswith('.gltf'):
        return read_gltf_json(path)
    with open(path, 'rb') as f:
        data = f.read()
    if len(data) < 20 or data[:4] != b'glTF':
        raise GlbError('não é um GLB (cabeçalho glTF ausente)')
    version, length = struct.unpack_from('<II', data, 4)
    if version != 2:
        raise GlbError(f'versão glTF {version} não suportada (esperado 2)')
    if length != len(data):
        raise GlbError(f'tamanho declarado {length} diferente do arquivo {len(data)}')
    off, gltf, binary = 12, None, b''
    while off < len(data):
        clen, ctype = struct.unpack_from('<II', data, off)
        chunk = data[off + 8: off + 8 + clen]
        if ctype == 0x4E4F534A:
            gltf = json.loads(chunk.decode('utf-8'))
        elif ctype == 0x004E4942:
            binary = chunk
        off += 8 + clen
    if gltf is None:
        raise GlbError('bloco JSON ausente')
    return gltf, binary


def read_accessor(gltf, binary, idx):
    acc = gltf['accessors'][idx]
    ncomp = NCOMP[acc['type']]
    fmt_c, size = COMP[acc['componentType']]
    count = acc['count']
    out = []
    if 'bufferView' not in acc:
        return [tuple([0] * ncomp)] * count, acc
    bv = gltf['bufferViews'][acc['bufferView']]
    base = bv.get('byteOffset', 0) + acc.get('byteOffset', 0)
    stride = bv.get('byteStride', ncomp * size)
    normalized = acc.get('normalized', False)
    for i in range(count):
        vals = struct.unpack_from('<' + fmt_c * ncomp, binary, base + i * stride)
        if normalized and acc['componentType'] in (5121, 5123):
            scale = 255.0 if acc['componentType'] == 5121 else 65535.0
            vals = tuple(v / scale for v in vals)
        out.append(vals)
    return out, acc


def png_size(b):
    if b[:8] == b'\x89PNG\r\n\x1a\n':
        w, h = struct.unpack_from('>II', b, 16)
        return w, h
    return None


def jpeg_size(b):
    if b[:2] != b'\xff\xd8':
        return None
    i = 2
    while i < len(b) - 9:
        if b[i] != 0xFF:
            i += 1
            continue
        marker = b[i + 1]
        if marker in (0xC0, 0xC1, 0xC2):
            h, w = struct.unpack_from('>HH', b, i + 5)
            return w, h
        seg = struct.unpack_from('>H', b, i + 2)[0]
        i += 2 + seg
    return None


def classify_bone(name):
    """Devolve (chave, lado) para um nome de osso, ou None."""
    n = re.sub(r'^mixamorig\d*:', '', name).lower()
    if any(w in n for w in FINGER_WORDS):
        side = 'esq' if ('left' in n or re.search(r'(^|[._])l($|[._0-9])', n)) else (
            'dir' if ('right' in n or re.search(r'(^|[._])r($|[._0-9])', n)) else '?')
        return ('dedo', side)
    for key, words in REQUIRED.items():
        if any(w in n for w in words):
            return (key, 'centro')
    side = 'esq' if ('left' in n or re.search(r'(^|[._])l($|[._0-9])', n)) else (
        'dir' if ('right' in n or re.search(r'(^|[._])r($|[._0-9])', n)) else None)
    if side is None:
        return None
    for key, words in SIDED.items():
        if key == 'braco' and 'forearm' in n:
            continue
        if any(w in n for w in words):
            return (key, side)
    return None


def inspect(path):
    gltf, binary = read_glb(path)
    rep = {'arquivo': path, 'erros': [], 'avisos': []}
    rep['generator'] = gltf.get('asset', {}).get('generator', '')

    # malha
    tris = verts = 0
    min_y, max_y = math.inf, -math.inf
    prims = 0
    mesh_nodes = []
    for mesh in gltf.get('meshes', []):
        for prim in mesh.get('primitives', []):
            prims += 1
            mode = prim.get('mode', 4)
            pos_idx = prim['attributes'].get('POSITION')
            if pos_idx is None:
                continue
            pos, pacc = read_accessor(gltf, binary, pos_idx)
            verts += len(pos)
            for p in pos:
                min_y = min(min_y, p[1])
                max_y = max(max_y, p[1])
            if 'indices' in prim:
                n = gltf['accessors'][prim['indices']]['count']
            else:
                n = len(pos)
            tris += (n // 3) if mode == 4 else max(0, n - 2)
    rep['malha'] = {'primitivas': prims, 'vertices': verts, 'triangulos': tris}
    if min_y <= max_y:
        rep['altura_m'] = round(max_y - min_y, 3)
        if not (1.5 <= max_y - min_y <= 2.1):
            rep['avisos'].append(f'altura da malha {max_y - min_y:.2f} m: esperado ~1,8 m (verificar escala)')

    # materiais e texturas
    mats = gltf.get('materials', [])
    rep['materiais'] = {
        'total': len(mats),
        'sem_pbr_metallic_roughness': sum(1 for m in mats if 'pbrMetallicRoughness' not in m),
        'sem_textura_base_color': sum(1 for m in mats if 'baseColorTexture' not in m.get('pbrMetallicRoughness', {})),
    }
    imgs = []
    for im in gltf.get('images', []):
        entry = {'mime': im.get('mimeType', '')}
        if 'bufferView' in im:
            bv = gltf['bufferViews'][im['bufferView']]
            b = binary[bv.get('byteOffset', 0): bv.get('byteOffset', 0) + bv['byteLength']]
            entry['bytes'] = len(b)
            size = png_size(b) or jpeg_size(b)
            if size:
                entry['largura'], entry['altura'] = size
        elif 'uri' in im:
            entry['uri_externa'] = im['uri'][:80]
            rep['avisos'].append('textura externa (uri): o jogo precisa das texturas embutidas no GLB')
        imgs.append(entry)
    rep['texturas'] = imgs
    for e in imgs:
        if e.get('largura', 0) > 2048 or e.get('altura', 0) > 2048:
            rep['avisos'].append(f"textura {e.get('largura')}x{e.get('altura')}: acima de 2048 px (reduzir para Android)")

    # esqueleto
    skins = gltf.get('skins', [])
    rep['esqueleto'] = {'skins': len(skins), 'ossos': 0}
    if not skins:
        rep['erros'].append('nenhum skin: o personagem não é deformável (sem esqueleto)')
    joint_names = {}
    for s in skins:
        for j in s.get('joints', []):
            node = gltf['nodes'][j]
            joint_names[j] = node.get('name', f'joint{j}')
    rep['esqueleto']['ossos'] = len(joint_names)
    names = list(joint_names.values())
    rep['esqueleto']['prefixo_mixamo'] = any(n.lower().startswith('mixamorig') for n in names)

    found = {}
    for n in names:
        c = classify_bone(n)
        if c is None:
            continue
        found[c] = found.get(c, 0) + 1
    rig = {}
    for key in REQUIRED:
        rig[key] = found.get((key, 'centro'), 0) > 0
    for key in SIDED:
        for side in ('esq', 'dir'):
            rig[f'{key}_{side}'] = found.get((key, side), 0) > 0
    finger_count = sum(v for (k, s), v in found.items() if k == 'dedo')
    rig['dedos'] = finger_count
    rep['rig'] = rig
    missing = [k for k, v in rig.items() if v is False]
    if missing:
        rep['erros'].append('ossos humanoides ausentes: ' + ', '.join(missing))
    if finger_count < 10:
        rep['erros'].append(f'dedos encontrados: {finger_count} (esperado 10, 5 por mão)')

    # skinning: influências e soma dos pesos
    max_inf = 0
    max_err = 0.0
    used = set()
    bad_vertices = 0
    for mesh in gltf.get('meshes', []):
        for prim in mesh.get('primitives', []):
            a = prim['attributes']
            if 'JOINTS_0' not in a or 'WEIGHTS_0' not in a:
                continue
            joints, _ = read_accessor(gltf, binary, a['JOINTS_0'])
            weights, _ = read_accessor(gltf, binary, a['WEIGHTS_0'])
            for jv, wv in zip(joints, weights):
                nz = [(j, w) for j, w in zip(jv, wv) if w > 1e-6]
                max_inf = max(max_inf, len(nz))
                for j, _w in nz:
                    used.add(j)
                s = sum(wv)
                err = abs(s - 1.0)
                max_err = max(max_err, err)
                if err > 1e-3:
                    bad_vertices += 1
    rep['skinning'] = {
        'max_influencias_por_vertice': max_inf,
        'erro_maximo_soma_pesos': round(max_err, 6),
        'vertices_com_soma_invalida': bad_vertices,
        'ossos_sem_peso': len(joint_names) - len(used & set(joint_names)),
    }
    if max_inf > 4:
        rep['erros'].append(f'{max_inf} influências por vértice (o jogo aceita 4)')
    if bad_vertices:
        rep['erros'].append(f'{bad_vertices} vértices com pesos que não somam 1')

    # animações
    anims = []
    for a in gltf.get('animations', []):
        targets = sorted({gltf['nodes'][c['target']['node']].get('name', '?')
                          for c in a.get('channels', []) if 'node' in c['target']})
        durations = []
        for s in a.get('samplers', []):
            times, _ = read_accessor(gltf, binary, s['input'])
            if times:
                durations.append(times[-1][0])
        anims.append({'nome': a.get('name', ''), 'canais': len(a.get('channels', [])),
                      'duracao_s': round(max(durations), 3) if durations else 0.0,
                      'ossos_animados': len(targets)})
    rep['animacoes'] = anims
    rep['ok'] = not rep['erros']
    return rep


def summary(rep):
    lines = [f"Arquivo: {rep['arquivo']}", f"Gerador: {rep.get('generator') or '(desconhecido)'}"]
    m = rep['malha']
    lines.append(f"Malha: {m['vertices']} vértices, {m['triangulos']} triângulos, {m['primitivas']} primitivas")
    if 'altura_m' in rep:
        lines.append(f"Altura: {rep['altura_m']} m")
    e = rep['esqueleto']
    lines.append(f"Esqueleto: {e['ossos']} ossos, {e['skins']} skin(s), prefixo Mixamo: {e['prefixo_mixamo']}")
    lines.append(f"Dedos: {rep['rig']['dedos']}")
    s = rep['skinning']
    lines.append(f"Skinning: até {s['max_influencias_por_vertice']} influências/vértice, "
                 f"erro máx. da soma {s['erro_maximo_soma_pesos']}, ossos sem peso {s['ossos_sem_peso']}")
    lines.append(f"Materiais: {rep['materiais']['total']}, texturas: {len(rep['texturas'])}")
    for t in rep['texturas']:
        lines.append(f"  textura {t.get('mime', '')} {t.get('largura', '?')}x{t.get('altura', '?')} ({t.get('bytes', 0)} bytes)")
    lines.append(f"Animações: {len(rep['animacoes'])}")
    for a in rep['animacoes']:
        lines.append(f"  {a['nome'] or '(sem nome)'}: {a['duracao_s']} s, {a['ossos_animados']} ossos")
    for w in rep['avisos']:
        lines.append('AVISO: ' + w)
    for x in rep['erros']:
        lines.append('ERRO: ' + x)
    lines.append('RESULTADO: ' + ('APTO para análise visual' if rep['ok'] else 'NÃO APROVADO na checagem automática'))
    return '\n'.join(lines)


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return 2
    path = argv[1]
    try:
        rep = inspect(path)
    except GlbError as e:
        print('ERRO: ' + str(e))
        return 1
    print(summary(rep))
    if '--json' in argv:
        out = argv[argv.index('--json') + 1]
        with open(out, 'w', encoding='utf-8') as f:
            json.dump(rep, f, ensure_ascii=False, indent=2)
    return 0 if rep['ok'] else 1


if __name__ == '__main__':
    sys.exit(main(sys.argv))
