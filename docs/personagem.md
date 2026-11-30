# Personagem: SemLimites_Operador (Ara 3D Gen)

## Decisão

- **Aprovado para integração técnica** (protótipo): humano completo, rig Mixamo com 66 ossos, 40 ossos de dedos, `WeaponR`, pose T, 38 materiais, 23 texturas, rifle na mão.
- **Não aprovado para distribuição comercial ainda**: a origem dos clipes de combate (rifle, tiro, recarga, morte) não está documentada na licença do exportador. Ver `docs/licencas.md`.
- Versão de malha candidata a Android: **não gerada ainda** com as texturas reduzidas. O `params.json` regenera a versão `medium` (~60 mil triângulos).

## Fonte

- Ferramenta: `ara3d` 0.22.0 (npm, MIT), usada pela CLI (`npx ara3d export --params ...`). O site `ara3dgen.com` e o repositório `olatunde85/3d-gen` não estavam acessíveis nesta sessão, então a documentação foi lida no README do pacote npm, na saída da CLI e no schema (`ara3d schema character`).
- Preset base: "The Soldier". Parâmetros de personalização em `SemLimites_Operador.params.json`.
- Export original, sem alterações: `glb/`, `README.txt`, `LICENSE.txt`, `rig.json`, `params.json`, clipes em `clips/`. O ZIP completo (64 MB) não está no repositório; o `params.json` regenera tudo.

## Análise visual (pré-visualização com Chromium, `tools/character/preview/render.js`)

| Vista | Resultado |
|---|---|
| Frontal, T-pose | Humano completo. Colete tático com bolsos, calça de carga, botas de combate, luvas, cinto, cabelo curto, barba por fazer. Rifle na mão direita. |
| Close da cabeça | Olhos, nariz, lábios e barba. Os óculos escuros escondem os olhos. Rosto ainda genérico, sem detalhe de pele fino. |
| Clipe `rifle_idle` (low ready) | Carrega e toca. Duas mãos no rifle. Cano para frente e levemente para baixo, mas **não totalmente para baixo** como pedido. |
| Clipe `rifle_aim` (lateral) | Rifle firmado com as duas mãos, coronha no ombro, cano para frente. Na vista frontal o cano fica escondido. |

Pontos a corrigir antes do jogo: óculos (remover para identidade do rosto); postura de transporte com o cano mais baixo; texturas de 2048 px são pesadas para Android.

## Medidas (inspetor `tools/character/glb_inspect.py`)

- Altura 1,92 m (com rifle na caixa); 179.922 triângulos na versão `high`; 3,7 milhões de vértices.
- 66 ossos (o `rig.json` diz 66; o documento de planejamento falava em 65).
- Skinning: até 4 influências por vértice; 15 ossos sem peso (dedos finais e pontas, sem efeito visual relevante).
- 40 ossos de dedos; `WeaponR` presente.
- 23 texturas embutidas (de 64 a 2048 px).

## Lacunas

- Nenhum clipe de **deitado** (loop) e nenhum de **agachado andando desarmado**.
- Clipes de rifle com origem não documentada (ver licença).
- Sem troca/saque de arma.
- Rosto ainda não personalizado com a identidade do SEM LIMITES (usa o preset base).

## Integração no libGDX (pendente)

Não foi integrado ao jogo ainda. O libGDX não lê GLB sem biblioteca: a escolha é `gdx-gltf` (JitPack, compatível com libGDX 1.9.11+). O JitPack não é acessível nesta sessão, então a integração não pode ser compilada aqui. O bot da sala de treinamento continua sendo a cápsula temporária. O contrato de dados (ossos, `WeaponR`, clipes existentes) já tem teste Java: `CharacterRigContractTest` e `AnimationClipsTest`.
