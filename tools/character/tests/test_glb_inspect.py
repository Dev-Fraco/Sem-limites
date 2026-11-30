import os
import sys
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..'))
sys.path.insert(0, HERE)

import glb_inspect  # noqa: E402
from make_fixture import HUMANOID, build_glb  # noqa: E402


class InspectTests(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp()

    def make(self, name, bones, **kw):
        return build_glb(os.path.join(self.dir, name), bones, **kw)

    def test_humanoide_completo_passa(self):
        rep = glb_inspect.inspect(self.make('ok.glb', HUMANOID))
        self.assertEqual([], rep['erros'])
        self.assertTrue(rep['ok'])
        self.assertEqual(10, rep['rig']['dedos'])
        self.assertTrue(rep['esqueleto']['prefixo_mixamo'])
        self.assertLessEqual(rep['skinning']['max_influencias_por_vertice'], 4)
        self.assertAlmostEqual(1.8, rep['altura_m'], places=2)
        self.assertEqual(1, len(rep['animacoes']))
        self.assertEqual('Walk', rep['animacoes'][0]['nome'])
        self.assertAlmostEqual(1.0, rep['animacoes'][0]['duracao_s'], places=3)

    def test_pe_direito_ausente_reprova(self):
        bones = [b for b in HUMANOID if b != 'mixamorig:RightFoot']
        rep = glb_inspect.inspect(self.make('sem_pe.glb', bones))
        self.assertFalse(rep['ok'])
        self.assertFalse(rep['rig']['pe_dir'])
        self.assertTrue(any('pe_dir' in e for e in rep['erros']))

    def test_poucos_dedos_reprova(self):
        bones = [b for b in HUMANOID if 'Thumb' not in b and 'Pinky' not in b]
        rep = glb_inspect.inspect(self.make('poucos_dedos.glb', bones))
        self.assertFalse(rep['ok'])
        self.assertEqual(6, rep['rig']['dedos'])

    def test_mais_de_quatro_influencias_reprova(self):
        rep = glb_inspect.inspect(self.make('cinco.glb', HUMANOID, weights_per_vertex=5))
        self.assertFalse(rep['ok'])
        self.assertTrue(any('soma' in e or 'influências' in e for e in rep['erros']))

    def test_sem_animacao_nao_reprova_mas_informa(self):
        rep = glb_inspect.inspect(self.make('sem_anim.glb', HUMANOID, add_animation=False))
        self.assertTrue(rep['ok'])
        self.assertEqual([], rep['animacoes'])

    def test_arquivo_que_nao_e_glb(self):
        p = os.path.join(self.dir, 'lixo.glb')
        with open(p, 'wb') as f:
            f.write(b'nao e glb' * 4)
        with self.assertRaises(glb_inspect.GlbError):
            glb_inspect.read_glb(p)


if __name__ == '__main__':
    unittest.main()
