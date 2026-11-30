#!/bin/sh
# Baixa three.js (MIT) pelo npm para a pré-visualização. Não é commitado: rode antes de usar preview/.
set -e
cd "$(dirname "$0")"
rm -rf vendor && mkdir -p vendor && cd vendor
npm pack three@0.160.0 --silent >/dev/null
tar -xzf three-0.160.0.tgz
mv package three && rm three-0.160.0.tgz
echo "three.js 0.160.0 em $(pwd)/three"
