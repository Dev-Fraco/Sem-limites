#!/usr/bin/env python3
"""
Reduz as texturas embutidas de um GLB sem tocar em malha, esqueleto, pesos ou animação.

- Imagens maiores que --max px são redimensionadas (LANCZOS). A proporção é mantida.
- O formato é preservado: PNG continua PNG (mapas de normal e máscara precisam de canal exato),
  JPEG continua JPEG (qualidade alta). Mapas de normal em PNG não são renormalizados.
- Os bufferViews são reempacotados; os accessors continuam apontando para os mesmos bufferViews.

Uso: python3 optimize_glb.py entrada.glb saida.glb --max 1024
"""
import argparse
import io
import json
import struct

from PIL import Image


def read(path):
    with open(path, 'rb') as f:
        data = f.read()
    assert data[:4] == b'glTF', 'não é GLB'
    off, gltf, binary = 12, None, b''
    while off < len(data):
        clen, ctype = struct.unpack_from('<II', data, off)
        chunk = data[off + 8: off + 8 + clen]
        if ctype == 0x4E4F534A:
            gltf = json.loads(chunk.decode('utf-8'))
        elif ctype == 0x004E4942:
            binary = chunk
        off += 8 + clen
    return gltf, binary


def write(path, gltf, binary):
    js = json.dumps(gltf, separators=(',', ':')).encode('utf-8')
    js += b' ' * ((-len(js)) % 4)
    binary += b'\x00' * ((-len(binary)) % 4)
    total = 12 + 8 + len(js) + 8 + len(binary)
    with open(path, 'wb') as f:
        f.write(b'glTF' + struct.pack('<II', 2, total))
        f.write(struct.pack('<II', len(js), 0x4E4F534A) + js)
        f.write(struct.pack('<II', len(binary), 0x004E4942) + binary)


def resize_image(raw, mime, max_px):
    im = Image.open(io.BytesIO(raw))
    w, h = im.size
    out = io.BytesIO()
    if max(w, h) <= max_px:
        return raw, (w, h), (w, h)
    scale = max_px / max(w, h)
    nw, nh = max(1, round(w * scale)), max(1, round(h * scale))
    im2 = im.resize((nw, nh), Image.LANCZOS)
    if mime == 'image/jpeg':
        im2.convert('RGB').save(out, format='JPEG', quality=92, optimize=True)
    else:
        im2.save(out, format='PNG', optimize=True)
    return out.getvalue(), (w, h), (nw, nh)


def optimize(src, dst, max_px):
    gltf, binary = read(src)
    views = gltf['bufferViews']
    new_bytes = {}          # índice do bufferView -> bytes novos (só imagens)
    report = []
    for i, img in enumerate(gltf.get('images', [])):
        if 'bufferView' not in img:
            continue
        bv = views[img['bufferView']]
        raw = binary[bv.get('byteOffset', 0): bv.get('byteOffset', 0) + bv['byteLength']]
        mime = img.get('mimeType', '')
        data, before, after = resize_image(raw, mime, max_px)
        new_bytes[img['bufferView']] = data
        report.append((i, mime, before, after, len(raw), len(data)))

    # reempacota: cada bufferView vira um bloco alinhado no novo buffer
    chunks = []
    cursor = 0
    for idx, bv in enumerate(views):
        if idx in new_bytes:
            data = new_bytes[idx]
        else:
            off = bv.get('byteOffset', 0)
            data = binary[off: off + bv['byteLength']]
        pad = (-cursor) % 4
        chunks.append(b'\x00' * pad)
        cursor += pad
        bv['byteOffset'] = cursor
        bv['byteLength'] = len(data)
        chunks.append(data)
        cursor += len(data)
    new_binary = b''.join(chunks)
    gltf['buffers'][0]['byteLength'] = len(new_binary)
    write(dst, gltf, new_binary)
    return report


if __name__ == '__main__':
    ap = argparse.ArgumentParser()
    ap.add_argument('src')
    ap.add_argument('dst')
    ap.add_argument('--max', type=int, default=1024)
    a = ap.parse_args()
    rep = optimize(a.src, a.dst, a.max)
    for i, mime, before, after, b0, b1 in rep:
        print(f'imagem {i:2d} {mime:10s} {before[0]}x{before[1]} -> {after[0]}x{after[1]}  {b0/1024:.0f} KB -> {b1/1024:.0f} KB')
    print(f'{len(rep)} imagens processadas')
