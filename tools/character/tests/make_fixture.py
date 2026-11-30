"""Gera um GLB SINTÉTICO com esqueleto estilo Mixamo, para testar o inspetor. Não é um ativo do jogo."""
import json
import struct


def build_glb(path, bones, weights_per_vertex=4, add_animation=True, texture_png=None):
    """bones: lista de nomes; a primeira é a raiz; cada osso é filho do anterior (cadeia)."""
    bin_parts = []
    buf = bytearray()

    def add_view(data, target=None):
        pad = (-len(buf)) % 4
        buf.extend(b'\x00' * pad)
        off = len(buf)
        buf.extend(data)
        bv = {'buffer': 0, 'byteOffset': off, 'byteLength': len(data)}
        if target:
            bv['target'] = target
        return bv

    # malha: caixa de 1,8 m de altura, 8 vértices
    pos = [(-0.2, 0, -0.1), (0.2, 0, -0.1), (0.2, 0, 0.1), (-0.2, 0, 0.1),
           (-0.2, 1.8, -0.1), (0.2, 1.8, -0.1), (0.2, 1.8, 0.1), (-0.2, 1.8, 0.1)]
    idx = [0, 1, 2, 0, 2, 3, 4, 6, 5, 4, 7, 6, 0, 4, 5, 0, 5, 1, 1, 5, 6, 1, 6, 2, 2, 6, 7, 2, 7, 3, 3, 7, 4, 3, 4, 0]
    n = len(bones)
    joints = []
    wts = []
    for i, p in enumerate(pos):
        j = [min(i * 0 + (1 if p[1] > 0.9 else 0), n - 1), min(2, n - 1), 0, 0]
        if weights_per_vertex >= 3:
            j = [(0 if p[1] < 0.9 else min(1, n - 1)), min(n - 1, 2), min(n - 1, 3), 0]
        joints.append(tuple(j))
        wts.append((0.5, 0.3, 0.2, 0.0) if weights_per_vertex >= 3 else (1.0, 0.0, 0.0, 0.0))
    if weights_per_vertex == 5:
        joints = [(0, 1, 2, 3)] * len(pos)
        wts = [(0.2, 0.2, 0.2, 0.2)] * len(pos)  # soma 0.8: inválido de propósito
    pb = b''.join(struct.pack('<3f', *p) for p in pos)
    ib = b''.join(struct.pack('<H', i) for i in idx)
    jb = b''.join(struct.pack('<4H', *j) for j in joints)
    wb = b''.join(struct.pack('<4f', *w) for w in wts)
    ibm = b''.join(struct.pack('<16f', *([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1])) for _ in range(n))
    views = [add_view(pb, 34962), add_view(ib, 34963), add_view(jb, 34962), add_view(wb, 34962), add_view(ibm)]
    accessors = [
        {'bufferView': 0, 'componentType': 5126, 'count': len(pos), 'type': 'VEC3',
         'min': [-0.2, 0, -0.1], 'max': [0.2, 1.8, 0.1]},
        {'bufferView': 1, 'componentType': 5123, 'count': len(idx), 'type': 'SCALAR'},
        {'bufferView': 2, 'componentType': 5123, 'count': len(joints), 'type': 'VEC4'},
        {'bufferView': 3, 'componentType': 5126, 'count': len(wts), 'type': 'VEC4'},
        {'bufferView': 4, 'componentType': 5126, 'count': n, 'type': 'MAT4'},
    ]
    nodes = []
    skin_joints = []
    for i, name in enumerate(bones):
        node = {'name': name, 'translation': [0, 0.1 if i else 0.9, 0]}
        if i + 1 < n:
            node['children'] = [i + 1]
        nodes.append(node)
        skin_joints.append(i)
    mesh_node = {'name': 'Body', 'mesh': 0, 'skin': 0}
    nodes.append(mesh_node)
    gltf = {
        'asset': {'version': '2.0', 'generator': 'fixture-sintetico'},
        'scene': 0,
        'scenes': [{'nodes': [0, len(nodes) - 1]}],
        'nodes': nodes,
        'meshes': [{'primitives': [{'attributes': {'POSITION': 0, 'JOINTS_0': 2, 'WEIGHTS_0': 3}, 'indices': 1, 'material': 0}]}],
        'skins': [{'joints': skin_joints, 'inverseBindMatrices': 4}],
        'materials': [{'name': 'Roupa', 'pbrMetallicRoughness': {'baseColorFactor': [0.2, 0.3, 0.2, 1]}}],
        'accessors': accessors,
        'bufferViews': views,
        'buffers': [{'byteLength': len(buf)}],
    }
    if add_animation:
        tb = struct.pack('<2f', 0.0, 1.0)
        ob = struct.pack('<8f', 0, 0, 0, 1, 0, 0, 0, 1)
        tv = add_view(tb)
        ov = add_view(ob)
        views_len = len(gltf['bufferViews'])
        gltf['bufferViews'] += [tv, ov]
        gltf['accessors'] += [
            {'bufferView': views_len, 'componentType': 5126, 'count': 2, 'type': 'SCALAR', 'min': [0.0], 'max': [1.0]},
            {'bufferView': views_len + 1, 'componentType': 5126, 'count': 2, 'type': 'VEC4'},
        ]
        gltf['animations'] = [{'name': 'Walk', 'samplers': [{'input': 5, 'output': 6, 'interpolation': 'LINEAR'}],
                               'channels': [{'sampler': 0, 'target': {'node': 0, 'path': 'rotation'}}]}]
    gltf['buffers'] = [{'byteLength': len(buf)}]
    gltf['materials'] = gltf['materials']
    raw = bytes(buf)
    json_bytes = json.dumps(gltf, separators=(',', ':')).encode('utf-8')
    json_bytes += b' ' * ((-len(json_bytes)) % 4)
    raw += b'\x00' * ((-len(raw)) % 4)
    total = 12 + 8 + len(json_bytes) + 8 + len(raw)
    with open(path, 'wb') as f:
        f.write(b'glTF' + struct.pack('<II', 2, total))
        f.write(struct.pack('<II', len(json_bytes), 0x4E4F534A) + json_bytes)
        f.write(struct.pack('<II', len(raw), 0x004E4942) + raw)
    return path


HUMANOID = ['mixamorig:Hips', 'mixamorig:Spine', 'mixamorig:Spine1', 'mixamorig:Neck', 'mixamorig:Head',
            'mixamorig:LeftShoulder', 'mixamorig:LeftArm', 'mixamorig:LeftForeArm', 'mixamorig:LeftHand',
            'mixamorig:RightShoulder', 'mixamorig:RightArm', 'mixamorig:RightForeArm', 'mixamorig:RightHand',
            'mixamorig:LeftUpLeg', 'mixamorig:LeftLeg', 'mixamorig:LeftFoot',
            'mixamorig:RightUpLeg', 'mixamorig:RightLeg', 'mixamorig:RightFoot',
            'mixamorig:LeftHandThumb1', 'mixamorig:LeftHandIndex1', 'mixamorig:LeftHandMiddle1',
            'mixamorig:LeftHandRing1', 'mixamorig:LeftHandPinky1',
            'mixamorig:RightHandThumb1', 'mixamorig:RightHandIndex1', 'mixamorig:RightHandMiddle1',
            'mixamorig:RightHandRing1', 'mixamorig:RightHandPinky1']
