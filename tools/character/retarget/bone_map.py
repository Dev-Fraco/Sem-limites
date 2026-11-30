"""
Mapa de ossos para retargeting: rig do Quaternius Universal Animation Library (ossos DEF-*) -> nomes Mixamo.
Quando o personagem definitivo chegar, o mesmo mapa (ou um mapa do rig dele) leva as animações para o esqueleto.
Os nomes-alvo são os do padrão Mixamo, que o inspetor (glb_inspect.py) já reconhece como humanoide.
"""

SIDES = {'L': 'Left', 'R': 'Right'}


def build_map():
    m = {
        'DEF-hips': 'mixamorig:Hips',
        'DEF-spine.001': 'mixamorig:Spine',
        'DEF-spine.002': 'mixamorig:Spine1',
        'DEF-spine.003': 'mixamorig:Spine2',
        'DEF-neck': 'mixamorig:Neck',
        'DEF-head': 'mixamorig:Head',
    }
    for s, side in SIDES.items():
        m[f'DEF-shoulder.{s}'] = f'mixamorig:{side}Shoulder'
        m[f'DEF-upper_arm.{s}'] = f'mixamorig:{side}Arm'
        m[f'DEF-forearm.{s}'] = f'mixamorig:{side}ForeArm'
        m[f'DEF-hand.{s}'] = f'mixamorig:{side}Hand'
        m[f'DEF-thigh.{s}'] = f'mixamorig:{side}UpLeg'
        m[f'DEF-shin.{s}'] = f'mixamorig:{side}Leg'
        m[f'DEF-foot.{s}'] = f'mixamorig:{side}Foot'
        m[f'DEF-toe.{s}'] = f'mixamorig:{side}ToeBase'
        for finger, mix in (('thumb', 'Thumb'), ('f_index', 'Index'), ('f_middle', 'Middle'),
                            ('f_ring', 'Ring'), ('f_pinky', 'Pinky')):
            for i in (1, 2, 3):
                m[f'DEF-{finger}.0{i}.{s}'] = f'mixamorig:{side}Hand{mix}{i}'
    return m


def unmapped(bone_names):
    """Ossos DEF-* sem destino no mapa (deve ser vazio para o rig do Quaternius)."""
    mapping = build_map()
    return [n for n in bone_names if n.startswith('DEF-') and n not in mapping]
