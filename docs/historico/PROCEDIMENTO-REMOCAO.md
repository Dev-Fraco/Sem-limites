# Remoção de clipes bloqueados do histórico do Git

**Status: NÃO EXECUTADO.** Reescrever o histórico do `main` e fazer force push exige autorização explícita do responsável pelo repositório.

## Por que

Os clipes sem origem documentada (ver `docs/licencas-animacoes.md`) foram commitados em `e05eea2` e `5c107a5`. Mesmo removidos da árvore atual, seus blobs continuam acessíveis no histórico. Lista exata: `arquivos-bloqueados-no-historico.txt` (24 caminhos distintos, gerados a partir de `git log --all`).

## Riscos antes de executar

1. **Força no `main`.** Todos os 8 commits mudam de SHA. Quem tiver clone ou fork antigo precisará de `git fetch` + reset.
2. **CI e referências.** Execuções do Actions, links de commit e comentários que citam SHAs antigos deixam de apontar para o histórico novo.
3. **Branch protection.** Se o `main` estiver protegido, o force push será recusado, e será preciso desativar a proteção temporariamente.
4. **Cópias externas.** Forks, caches de CI e clones locais continuam com os blobs. A remoção do histórico não apaga cópias que já foram baixadas.
5. **Irreversibilidade.** Sem backup, o histórico antigo se perde do remoto. Por isso o backup é a primeira etapa.

## Procedimento (quando autorizado)

```bash
# 1. backup completo (espelho + bundle)
git clone --mirror https://github.com/Dev-Fraco/Sem-limites.git sem-limites-backup.git
git -C sem-limites-backup.git bundle create ../sem-limites-backup-$(date +%F).bundle --all
sha256sum ../sem-limites-backup-*.bundle > ../sem-limites-backup-*.sha256

# 2. trabalhar num clone NOVO (não no original)
git clone https://github.com/Dev-Fraco/Sem-limites.git sem-limites-rewrite
cd sem-limites-rewrite

# 3. remover os caminhos (git-filter-repo; instalar com pip)
git filter-repo --invert-paths --paths-from-file ../arquivos-bloqueados-no-historico.txt --force

# 4. verificar: nenhum blob bloqueado restou
git rev-list --all --objects | grep -F -f ../arquivos-bloqueados-no-historico.txt || echo "OK: nenhum caminho bloqueado no histórico"

# 5. verificar a árvore: os 11 clipes aprovados continuam
git ls-tree -r HEAD --name-only | grep "clips/" | wc -l

# 6. SOMENTE com autorização explícita:
git remote add origin https://github.com/Dev-Fraco/Sem-limites.git
git push --force-with-lease origin main
git push --force origin --tags   # se houver tags
```

## Depois do force push

- Avisar quem tem clone que precisa de `git fetch --all && git reset --hard origin/main` (ou clonar de novo).
- Confirmar que a CI roda no novo `main`.
- Os blobs podem continuar acessíveis por SHA em cache do GitHub por algum tempo. O GitHub não garante a remoção imediata de objetos órfãos: usar o suporte do GitHub para remover objetos órfãos, se necessário.
- Não usar `git push --force` sem `--force-with-lease`.

## Alternativa sem reescrever o histórico

Manter o histórico e tratar o problema como uso proibido resolvido por remoção da árvore. Os blobs antigos continuam no histórico, então isso só resolve o uso futuro. Se a regra for "nunca distribuir", o histórico precisa ser reescrito.
