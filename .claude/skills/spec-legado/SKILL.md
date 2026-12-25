---
name: spec-legado
description: Extrai do código legado do AssinaLegis uma spec do comportamento atual de uma capacidade, com o fluxo do caso de uso, regras identificadas, evidências em arquivo e símbolo (ou linha), riscos de segurança e dúvidas para decisão humana. Use ao documentar uma capacidade existente em docs/specs ou antes de alterar um comportamento que ainda não tem spec. Para funcionalidade que ainda não existe, use spec-nova.
---

# Extrair spec do legado

Produza `docs/specs/<dominio>/<capacidade>.md` descrevendo o que o programa faz hoje. O código prova
o comportamento, não a intenção: nunca apresente um comportamento observado como regra aprovada.

Antes de começar, leia `docs/specs/README.md`: cabeçalho, marcadores, IDs, evidência, fluxo, varredura
de segurança, severidade e regras de publicação valem aqui sem exceção.

## Limites

- Não altere código, testes, `pom.xml` nem scripts de `packaging/`.
- Documente uma capacidade por vez. Se o pedido for amplo, proponha o recorte antes de ler tudo.
- Não leia `.pfx`, `.p12` nem credenciais. Não use certificado, token ou PIN reais, e não fale com
  servidor de verdade.
- Não proponha refatoração na spec. Riscos e incoerências vão para `Dúvidas`, e os de segurança
  também para `Riscos de segurança`.
- Trabalhe desde o início no branch `<dominio>-<capacidade>`, criado a partir do `main`. O repositório
  é público: se a spec tiver risco, esse branch não recebe push (seção `Publicação` do `README.md`).

## Processo

1. Localize a definição central da capacidade: a classe de serviço, as constantes e as chaves de
   configuração.
2. Procure **todos os pontos de entrada**, não só os óbvios: métodos `@FXML` dos controllers e os
   `onAction` dos FXML, `initialize()`, `App.start`, observadores de configuração (`ConfigObserver`),
   código que roda em `new Thread` e em `Platform.runLater`, e os scripts de `packaging/`.
3. Procure quem lê o estado e decide com ele: o que habilita ou desabilita um botão, filtra a lista,
   bloqueia um item ou escolhe entre dois caminhos.
4. Escreva o **Fluxo**: percorra o caso de uso como o usuário o percorre na tela, com toda saída
   (sucesso, cancelamento e cada erro). Para cada saída, responda as três perguntas do `README.md`. A
   saída que deixa o usuário sem resposta vira dúvida com a marca `[fluxo]`. O fluxo é levantado por
   leitura: o que só a execução na tela responde vira dúvida para o responsável conferir.
5. Aplique a varredura de segurança do `README.md` aos pontos encontrados nos passos 2 e 3.
6. Leia cada trecho inteiro antes de concluir. `return` no meio, `try` que engole a exceção, lambda e
   o que vem depois de um `runLater` mudam a regra.
7. Quando a leitura for ambígua, confirme com uma verificação sem escrita: um teste JUnit descartável,
   com certificado gerado na hora (como em `AssinaturaServiceTest`) e cliente HTTP de mentira, apagado
   antes do fim e nunca commitado.
8. Procure testes existentes e registre se a regra está coberta.
9. Use a instrução do Copilot do assunto (`.github/instructions/`), enquanto existir, como pista do que
   procurar. Ela nunca é evidência: o que ela diz e o código não faz vira dúvida.
10. Capacidade que fala com o servidor: confira cada rota, parâmetro e campo nos dois servidores, pelos
    levantamentos `~/.claude/plans/assinalegis/levantamento/compat-sapl.md` e `compat-cmj.md`. O que só
    um deles tem, ou o que eles fazem de modo diferente, é regra ou dúvida da spec. Não altere nada em
    `~/desenvolvimento/envs/sapl`.
11. Escreva a spec, ponha a linha dela no índice do `README.md` e confira se toda evidência citada
    continua correta: no Java ela cita o símbolo (`caminho/Arquivo.java::Classe.metodo`); nos demais
    arquivos, a linha (`caminho/arquivo.fxml:12`).
12. Rode `mvn -q test -Dtest=SpecsCheckTest` e resolva todos os achados. A spec só está pronta sem
    achados. Enquanto o `SpecsCheckTest` não existir (o `CLAUDE.md` diz, em "Em construção"), confira à
    mão, pela tabela de achados do `README.md`.

Spec com risco segue a seção `Publicação` do `README.md`: branch local, sem push, aviso imediato de
risco Crítico. Isso vale também para quem escrever o teste da correção: esta skill não altera testes.

## Com ultracode

Esta seção vale só quando uma mensagem do sistema confirmar que o ultracode está ligado. Sem essa
confirmação, ignore-a e não use workflow. Pergunta ou conversa não abre workflow, mesmo com o
ultracode ligado.

O ultracode autoriza o método, não o gasto. Valem os tetos do `CLAUDE.md` (seção "Consumo de agentes
e workflows"): `model` escrito em todo agente, no máximo 3 agentes por workflow, um workflow por
sessão, e a tabela do lançamento com o "ok" do responsável antes de cada um.

- O código de uma capacidade daqui cabe numa leitura: o levantamento é feito em linha. Workflow, só
  se o responsável pedir, com até 3 agentes que procuram por caminhos diferentes (pelos pontos de
  entrada, pelas chaves de configuração, pelas chamadas ao servidor), cada um com os arquivos e as
  faixas de linha enumerados.
- Cada regra e cada risco candidato é conferido em linha, lendo o trecho inteiro. Agente que tenta
  refutar, só para risco Crítico ou Alto: um para o lote, e não um por achado.
- A spec é escrita fora do workflow, num passo só, assim como os passos 11 e 12.
- Não conte com esta skill nem com as memórias nos agentes. O prompt de cada um diz: só leitura (sem
  editar arquivo do repositório, `git add` ou commit); sem `mvn`; não ler `.pfx` nem credenciais; nada
  contra servidor de verdade; não varrer o sistema de arquivos. Diz também a pergunta única do agente,
  os arquivos que ele lê, o teto de 25 chamadas de ferramenta, com a ordem de parar ali e devolver o
  que tem, e o arquivo, fora do repositório, em que ele grava os achados conforme saem.

## Formato

Cabeçalho conforme `docs/specs/README.md`, com `Status: observado` e o `Quando ler:` preenchido (uma
frase que começa por "Antes de" ou "Ao" e diz quando abrir a spec).

```markdown
## Escopo
## Fluxo
1. O usuário faz X. O sistema responde Y.
- E1 (passo 2). Erro: o que o usuário vê, como a tela fica e o que ele pode fazer. Regra: PREFIXO-004.
## Regras
- PREFIXO-001 [observado] Regra em uma frase. Evidência: `caminho/Arquivo.java::Classe.metodo`.
## Riscos de segurança
- PREFIXO-SEG-001 [Crítica] [observado] ... (formato completo em docs/specs/README.md)
## Dúvidas
- D1. Fato observado, risco concreto e pergunta a decidir.
- D2 [fluxo]. Saída em que o usuário fica sem saber o que houve ou o que fazer, e a pergunta a decidir.
## Fora do escopo
```

A seção `Fluxo` só entra em capacidade que o usuário opera pela tela.

## Ao terminar

Informe primeiro os riscos Críticos e Altos, depois as dúvidas que exigem decisão, das de maior
risco para as de menor, com as de `[fluxo]` agrupadas. Diga em que branch a spec ficou e se ele pode
ou não receber push.
