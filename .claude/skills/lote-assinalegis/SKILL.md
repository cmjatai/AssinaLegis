---
name: lote-assinalegis
description: Executa em sequência um intervalo de cartões já recortados do plano do AssinaLegis (~/.claude/plans/assinalegis/cartoes-al<N>.md), com um agente por cartão e um branch por cartão. A sessão é gerente, confere cada entrega por código, commita no branch do cartão e diz qual branch pode ir ao repositório público e qual só ao interno. Use quando o usuário pedir "lote al2-02 a al2-04 em assinalegis", "rode em lote os cartões X a Y", "execução em lote", "lote sequencial" ou "orquestre os cartões". Não use para um cartão só ("al2-01 do al-2 em assinalegis" é feito na própria sessão), para recortar cartões, nem para agentes em paralelo.
---

# Lote de cartões do AssinaLegis

Você é o **gerente**: prepara o branch, despacha, confere, commita e relata. Não executa cartão. O que
autoriza e limita este modo é a regra 14 de `~/.claude/plans/REGRAS-DE-CONSUMO.md`: leia as regras 1 a 14
antes de começar. Se algo aqui divergir delas, valem elas.

O que este lote tem de próprio:

- **Um branch por cartão**, criado do `main`, porque a spec com risco não pode ir ao
  repositório público, só ao interno, e a sem risco pode ir ao `main` sozinha.
- **O repositório é público.** O lote não faz push, nem ao público nem ao interno (remoto `interno`, privado):
  quem envia é o responsável. Mensagem de commit não diz que há risco, nem qual.
- **O pedido do lote é o pedido de commit**, só para os cartões do intervalo e só no branch de cada um. O
  "pare antes do commit" e o "um cartão por sessão, nenhum agente" dos cartões valem fora do lote.

## 1. Antes de lançar

1. **Modelo.** O gerente roda em Opus: em outro, diga e espere. Versões fixadas:
   `python3 ~/.claude/plans/ferramentas/confere_modelo.py --fixacao`. Saída diferente de 0: pare e diga.
2. **Recorte.** "lote al2-02 a al2-04" é `~/.claude/plans/assinalegis/cartoes-al2.md`. Leia as "Regras de
   todos os cartões" e a tabela. Não leia o plano, as specs nem o código. Do `LEIA-ME.md`, só a seção
   "Riscos avistados por leitura", que diz o que o responsável já sabe.
3. **Intervalo.** Todo cartão tem modelo e esforço no rótulo e dependências em "feito", ou feitas antes dele
   neste lote. Cartão de acordo (`AL2-<n>A`) é diálogo: não vira agente. Cartão que depende do token, do
   Windows ou da tela aberta também não: o lote para nele.
4. **Branches.** Se o recorte manda um branch por cartão, vale a seção 2. Se manda um branch só para a onda,
   ele já tem de estar ativo, e os passos de criar branch e voltar ao `main` não se aplicam.
5. **Checkout.** `git status --short` vazio, `main` ativo e igual ao `origin/main` conhecido
   (`git status -sb`), e nenhum branch com o nome que os cartões vão usar. Se não, pare e diga.
6. **Primeira resposta.** A tabela do intervalo (cartão, branch, modelo, esforço, entrega, depende de), o
   consumo previsto ("N agentes, um por vez: X em Opus, Y em Sonnet") e o canário: o primeiro cartão de um
   tipo que ainda não rodou em lote neste plano, depois do qual o lote para. O pedido com o intervalo é o ok:
   não espere outro, salvo se algo acima falhou.

## 2. Para cada cartão, nesta ordem

1. **Leia o bloco do cartão** e `grep -n "<ID>" <arquivo de cartões>`: obrigação escrita fora do bloco entra
   no prompt. Reconfira as faixas de linha citadas: os arquivos existem e a faixa ainda mostra o que o cartão
   diz (`grep -n` do método ou do título). Faixa deslocada vai corrigida no prompt.
2. **Crie o branch**: `git switch main && git switch -c <dominio>-<capacidade>`.
3. **Lance o agente**: `subagent_type: general-purpose`, `model` e `effort` do rótulo (Medium → `medium`,
   High → `high`), prompt pelo molde abaixo. Um por vez: espere o relatório, e não toque no checkout enquanto
   ele roda.
4. **Confira por código**, sem ler o que o agente leu:
   - o modelo que respondeu: `python3 ~/.claude/plans/ferramentas/confere_modelo.py <id do agente> --rotulo
     <opus|sonnet>`. Saída 1 ou 2 para o lote antes do commit;
   - **spec**: `bash .claude/skills/lote-assinalegis/confere_spec.sh <spec>` e
     `mvn -q test -Dtest=SpecsCheckTest`. O primeiro existe porque a checagem ignora, sem avisar, ID de spec
     que está em outro branch;
   - **código**: `git status --short` só com o que o cartão manda alterar, e `mvn -B test` com a saída inteira
     num arquivo. Diff em `pom.xml`, `packaging/` ou `src/main/resources`: o degrau 3 do `CLAUDE.md`, numa
     cópia fora do checkout;
   - **entrega fora do repositório**: `python3 ~/.claude/plans/ferramentas/confere_cartao.py <entrega>
     --teto <N>`, e `git status --short` vazio;
   - o Estado do cartão em "feito" e o parágrafo dele em "O que cada cartão deixou", sem descrever risco.
5. **Decida a publicação** da spec. O conferidor diz `PUSH NÃO` quando há `-SEG-`. Quando ele diz "a
   decidir", leia as seções `Regras` e `Dúvidas`: regra ou dúvida que descreve um comportamento explorável
   também impede o envio ao público, mesmo sem entrada `-SEG-`. Na dúvida, só ao interno. `PUSH NÃO` quer
   dizer "não ao público": aponte o branch com `git config branch.<branch>.pushRemote interno`.
6. **Devolva o que faltou** ao mesmo agente (SendMessage), com até 6 chamadas e resposta curta. Correção de
   forma, faça você e anote.
7. **Commite** no branch do cartão, só os arquivos dele, pelo nome. Mensagem neutra, no estilo do `git log`,
   como `spec api/contrato: comportamento do 1.2.0`.
8. **Volte ao `main`** (`git switch main`) e confirme `git status --short` vazio. O índice
   `docs/specs/README.md` ganha uma linha em cada branch: o conflito ao juntar se resolve mantendo todas.

## 3. Quando parar

- fim do intervalo, ou depois do canário, até o responsável olhar o medidor;
- risco **Crítico** que não esteja entre os "Riscos avistados por leitura": avise na hora. O que já está lá é
  sabido: vai no relato, com destaque, e o lote segue;
- "pare e avise" do cartão, dúvida de desenho, contradição entre regras acordadas;
- agente em modelo diferente do rótulo, ou modelo que não deu para conferir;
- falha que uma devolução não resolveu;
- aviso do responsável de que o limite passou da metade.

Dúvida que a spec registra para o responsável decidir (`D<n>`) não para o lote: é o produto do cartão.
Ao parar no meio de um cartão, o trabalho fica gravado no branch dele, sem commit, e o relato diz isso.

## 4. Relato ao parar

1. **Riscos Críticos e Altos**, por spec: só o ID, a severidade e a dúvida que pede a decisão.
2. **Por cartão**, em tabela: Cartão | Branch | Commit | Regras | Dúvidas | Destino (público ou só
   interno) | Modelo que rodou | Tokens | O que precisei fazer. Abaixo, o total de tokens por modelo.
3. **Branches a enviar ao interno**: a lista, com o aviso de que ainda não têm cópia fora desta máquina, e o
   comando pronto para o responsável rodar: `git push interno <branches>`.
4. **Acordos pendentes**: um por spec, na ordem sugerida. São diálogo, no branch de cada uma.
5. **Próximo cartão**, com o modelo. Se parou por dúvida, a dúvida e a sua recomendação.

## Molde do prompt do executor

Troque o que está entre `<>`. Mantenha as seções e a ordem.

```text
Você vai executar UM cartão, o <ID>, no repositório AssinaLegis (<raiz do repositório>), no branch
`<branch>`, já criado do `main` e ativo, com a árvore limpa. Trabalhe e responda em português. Faça o
trabalho você mesmo, sem abrir agente nem workflow. Você roda dentro de um lote: onde o cartão diz "um
cartão por sessão", "nenhum agente" ou "a primeira resposta diz a configuração", ignore; o gerente já
cuidou disso.

## O que ler, e só isto

1. `~/.claude/plans/REGRAS-DE-CONSUMO.md`, linhas 1 a 64.
2. `<arquivo de cartões>`: "Regras de todos os cartões", as abreviações e o seu cartão, linhas <a> a <b>.
3. <cartão de spec: `.claude/skills/<spec-legado ou spec-nova>/SKILL.md` e `docs/specs/README.md`, inteiros:
   são o procedimento e o formato. A seção "Com ultracode" não vale aqui.>
4. O que o cartão lista em "Ler", por inteiro nas faixas dadas: <lista, com as faixas reconferidas>.
5. <spec que o cartão cita e não está no `main`: `git show <branch>:docs/specs/<...>.md`.>

O que depender de arquivo fora da lista vai para "o que não foi conferido".

<cartão de spec: Antes de escrever que algo "só" acontece num caso, ou "nunca" acontece, procure com `grep -rn` em
`src/main/java` quem chama o método, inclusive construtores, e leia o trecho de cada chamada, mesmo fora das faixas.>

## O que fazer

<pergunta, entrega e condição de parada do cartão>. A entrega é `<caminho>`<, mais a linha dela no índice de
`docs/specs/README.md`>. Ao fim, <`mvn -q test -Dtest=SpecsCheckTest` sem achados | o teste da regra>.

## Limites

- No máximo <25> chamadas de ferramenta: junte comandos. Na última, pare e devolva o que tem.
- Crie o arquivo de entrega cedo e vá gravando.
- Não faça commit, push, `git add`, nem troque de branch. Não altere nada fora da entrega.
- Não rode `mvn package`, `mvn verify`, os perfis `deb` e `windows` nem o aplicativo.
- Não leia `.pfx`, `.p12`, credenciais nem `.claude/settings.local.json`. Certificado de teste se gera na
  hora. Nada contra servidor de verdade, nada de rede, nada de `find /` ou `find ~`.
- Teste descartável: apagado antes do fim.
- Risco Crítico novo, "Pare e avise se" do cartão, ou cartão que não cabe no teto: pare num ponto gravado e
  devolva na hora. <Riscos que o responsável já conhece neste assunto: lista. Esses, registre e siga.>

## Ao terminar, em `<arquivo de cartões>` (e nada além disto nesse arquivo)

1. O Estado do <ID> passa de "a fazer" a "feito".
2. Em "O que cada cartão deixou", um parágrafo "**<ID>** (<data>): ..." de duas a cinco linhas: número de
   regras, de riscos por severidade e de dúvidas, e o branch. Sem descrever risco.

## O que devolver (até 60 linhas)

- Situação: concluído, parado por condição do cartão, ou parado pelo teto.
- Arquivos criados e alterados.
- Riscos Críticos e Altos: ID, severidade e dúvida ligada.
- Dúvidas, uma por linha, com as de `[fluxo]` agrupadas.
- O que não leu ou não conferiu, uma coisa por linha.
- Quantas chamadas de ferramenta usou.
```
