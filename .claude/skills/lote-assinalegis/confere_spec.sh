#!/usr/bin/env bash
# Confere a spec entregue por um cartão do lote, antes do commit. Somente leitura.
# Uso, na raiz do repositório e no branch do cartão:
#   bash .claude/skills/lote-assinalegis/confere_spec.sh docs/specs/<dominio>/<capacidade>.md
# Sai com 1 se algo falhar. Cobre o que o SpecsCheckTest não vê: o que o cartão alterou, o tamanho da
# spec, o ID citado de spec que está em outro branch, e se o branch pode receber push.
set -uo pipefail

INDICE=docs/specs/README.md
TETO_DE_REGRAS=25
ID='[A-Z][A-Z0-9]*-[A-Z][A-Z0-9]*-(SEG-)?[0-9]{3}'
falhas=0

ok() { echo "OK     $*"; }
falha() { echo "FALHA  $*"; falhas=$((falhas + 1)); }

confere_branch() {
    local branch; branch=$(git branch --show-current)
    if [ -z "$branch" ] || [ "$branch" = main ]; then
        falha "branch: '${branch:-HEAD solto}'; o cartão tem branch próprio"
    elif [ "$(git merge-base HEAD main)" != "$(git rev-parse main)" ]; then
        falha "branch: $branch não parte do main atual"
    else
        ok "branch: $branch"
    fi
}

# O que difere do main, com ou sem commit, mais os arquivos novos.
confere_alterados() {
    local arquivo fora=0
    while IFS= read -r arquivo; do
        case "$arquivo" in "$spec" | "$INDICE") ;; *) falha "alterado fora do cartão: $arquivo"; fora=1 ;; esac
    done < <({ git diff --name-only main; git ls-files --others --exclude-standard; } | sort -u)
    [ $fora -eq 0 ] && ok "alterados: só a spec e o índice"
}

confere_regras() {
    local regras retiradas contagem
    regras=$(grep -E "^- $ID \[" "$spec" | grep -v -- '-SEG-' | grep -vcE "^- $ID \[retirada\]")
    retiradas=$(grep -E "^- $ID \[retirada\]" "$spec" | grep -vc -- '-SEG-')
    contagem="$regras em vigor, $retiradas retiradas"
    if [ "$regras" -eq 0 ]; then falha "regras: $contagem"
    elif [ "$regras" -gt $TETO_DE_REGRAS ]; then falha "regras: $contagem (teto $TETO_DE_REGRAS): propor a divisão"
    else ok "regras: $contagem"; fi
    echo "       dúvidas: $(grep -cE '^- D[0-9]+' "$spec"), com [fluxo]: $(grep -cE '^- D[0-9]+ \[fluxo\]' "$spec")"
}

# Procura cada ID citado aqui e definido fora daqui nas specs de todos os branches locais.
confere_ids_de_fora() {
    local id achou branch total=0 perdidos=0
    while IFS= read -r id; do
        grep -qE "^- $id \[" "$spec" && continue
        total=$((total + 1)); achou=
        while IFS= read -r branch; do
            if git grep -qE "^(- |\| )$id \[" "$branch" -- docs/specs; then achou=$branch; break; fi
        done < <(git for-each-ref --format='%(refname:short)' refs/heads)
        [ -n "$achou" ] || { falha "ID citado não existe em nenhum branch local: $id"; perdidos=1; }
    done < <(grep -oE "\b$ID\b" "$spec" | sort -u)
    [ $perdidos -eq 0 ] && ok "IDs de outras specs: $total"
}

mostra_publicacao() {
    local severidade
    if grep -qE -- '-SEG-[0-9]{3}' "$spec"; then
        echo "PUSH   NÃO: a spec tem ou cita risco (só ao repositório interno)"
        for severidade in Crítica Alta Média Baixa; do
            echo "       $severidade: $(grep -E "^- $ID \[$severidade\]" "$spec" | grep -c -- '-SEG-')"
        done
    else
        echo "PUSH   a decidir: sem entrada -SEG-; confira se nenhuma regra ou dúvida descreve um risco"
    fi
}

[ $# -eq 1 ] && [ -f "$1" ] && [ -f pom.xml ] || { echo "uso, na raiz: $0 docs/specs/<dominio>/<capacidade>.md"; exit 2; }
spec=$1
confere_branch
confere_alterados
confere_regras
confere_ids_de_fora
mostra_publicacao
[ $falhas -eq 0 ]
