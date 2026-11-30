import json
import os
import sys
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..'))
sys.path.insert(0, os.path.join(HERE, '..', 'retarget'))

import bone_map  # noqa: E402
import glb_inspect  # noqa: E402

LIB = os.environ.get('QUATERNIUS_UAL_GLTF', '')


class BoneMapTests(unittest.TestCase):
    def test_mapa_cobre_o_esqueleto_humanoide_completo(self):
        rep_names = list(bone_map.build_map().values())
        found = {}
        for n in rep_names:
            c = glb_inspect.classify_bone(n)
            if c:
                found[c] = found.get(c, 0) + 1
        for key in glb_inspect.REQUIRED:
            self.assertIn((key, 'centro'), found, key)
        for key in glb_inspect.SIDED:
            for side in ('esq', 'dir'):
                self.assertIn((key, side), found, f'{key} {side}')
        self.assertEqual(30, sum(v for (k, _s), v in found.items() if k == 'dedo'))

    def test_destinos_sao_unicos(self):
        values = list(bone_map.build_map().values())
        self.assertEqual(len(values), len(set(values)))

    @unittest.skipUnless(LIB and os.path.exists(LIB), 'defina QUATERNIUS_UAL_GLTF com o caminho do .gltf')
    def test_todos_os_ossos_do_quaternius_tem_destino(self):
        gltf, _ = glb_inspect.read_glb(LIB)
        names = [n.get('name', '') for n in gltf['nodes']]
        self.assertEqual([], bone_map.unmapped(names))


if __name__ == '__main__':
    unittest.main()
