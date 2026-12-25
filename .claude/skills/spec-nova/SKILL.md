---
name: spec-nova
description: Conduz uma funcionalidade nova do AssinaLegis da spec ao código. Escreve em docs/specs o fluxo do caso de uso, as regras desejadas e os requisitos de segurança modelados antes do código, resolve as dúvidas com o responsável, implementa com a regra concentrada numa classe de caso de uso e testes ligados às regras, e revisa a segurança do código escrito. Use ao criar uma funcionalidade ou capacidade que ainda não existe, ou ao mudar uma regra já especificada. Para documentar comportamento existente, use spec-legado.
---

# Funcionalidade nova: da spec ao código

A spec vem antes do código. Ela nasce com regras `[desejado]`, passa a `[acordado]` com decisão
humana e termina `[implementado]`, com teste para cada regra.

Antes de começar, leia `docs/specs/README.md`: cabeçalho, marcadores, IDs, evidência, fluxo, ligação
com os testes, varredura de segurança, severidade e publicação valem aqui.

## Limites

- Não leia `.pfx`, `.p12` nem credenciais. Não use certificado, token ou PIN reais, e não fale com
  servidor de verdade.
- Não implemente antes de as dúvidas que afetam a implementação estarem resolvidas.
- Não reformate arquivos fora do escopo.
- Siga o `CLAUDE.md`: branch próprio desde a primeira edição, inclusive a da spec; nenhum Singleton
  novo; dependência nova pede `requires` no `module-info.java`; o `pom.xml` e a versão do Java não
  mudam fora do cartão que trata disso; a versão do programa não muda.
- O cliente só usa o que o PortalCMJ **e** o SAPL oferecem. Rota, parâmetro ou campo novo nasce
  primeiro no PortalCMJ, com spec e teste lá: essa parte abre no cmj, não aqui. Nada se altera em
  `~/desenvolvimento/envs/sapl`.

## Onde fica cada regra

Concentre ao máximo a regra numa classe de caso de uso, que não conhece a tela. As demais peças
fazem só o essencial do seu propósito.

| Peça | Faz | Não faz |
| --- | --- | --- |
| Caso de uso | A regra: ordem dos passos, decisões por estado, validações, o que acontece em cada erro. Devolve resultado ou erro tipado | Tocar em componente JavaFX, abrir diálogo, ler preferências, rede ou arquivo por conta própria |
| Domínio (records e objetos de valor) | Dados e a integridade do próprio objeto | Acesso a rede, arquivo ou tela |
| Porta e adaptador (servidor, certificado, token, PDF, configuração) | Falar com o mundo de fora atrás de uma interface; traduzir o erro de fora em erro tipado | Decidir regra |
| Controller JavaFX | Ler a tela, chamar o caso de uso fora da thread da interface, mostrar o resultado e a mensagem | Decidir regra, montar requisição, escolher certificado, assinar |
| FXML e CSS | Apresentação | Regra |
| Script de instalação | Os passos da instalação | Regra do programa |

Consequências:

- Todo ponto de entrada chama o **mesmo** caso de uso, para que a regra valha em todos.
- As evidências das regras na spec apontam para o caso de uso. O ponto de entrada aparece no fluxo.
- As regras são testadas direto no caso de uso, sem JavaFX, com dublês das portas. Por ponto de
  entrada, basta o teste de que ele delega ao caso de uso e mostra o que o caso de uso devolveu.
- Cada classe recebe as colaboradoras pelo construtor, e o desenho diz o padrão de projeto de cada
  uma. Segredo (PIN, senha, token) trafega em `char[]` e é limpo ao fim do uso.
- Toda saída do fluxo tem a sua mensagem na spec: o que houve e o que o usuário pode fazer. O texto
  técnico do erro vai para o log, nunca sozinho para a tela.

O contrato de implementação (`docs/arquitetura.md`) ainda não foi escrito. Enquanto não existir, o
pacote, o nome e o padrão de cada classe nova são propostos no `Escopo` da spec e acordados com o
responsável antes do código. Quando existir, ele vale no lugar desta tabela.

## Processo

### 1. Recorte e leitura

1. Delimite a capacidade. Se o pedido for amplo, proponha o recorte antes de seguir.
2. Leia a spec da capacidade que será alterada e as que ela cita em `docs/specs/`.
3. Localize o que será reaproveitado: classes de caso de uso, portas e adaptadores que já existem.
4. Liste o legado que a funcionalidade toca. Comportamento legado sem spec que será alterado: rode a
   `spec-legado` só desse trecho, ou registre-o como dúvida.
5. Se a funcionalidade fala com o servidor, diga que rotas, parâmetros e campos usa e confira se os
   dois servidores os têm (`~/.claude/plans/assinalegis/levantamento/compat-sapl.md` e
   `compat-cmj.md`). O que faltar em um deles é dúvida, antes de qualquer código.

### 2. Spec `[desejado]`

Escreva `docs/specs/<dominio>/<capacidade>.md` com `Status: desejado`, no formato abaixo, e ponha a
linha dela no índice do `README.md`.

Comece pelo **Fluxo**: o caso de uso do começo ao fim, com toda saída (sucesso, cancelamento e cada
erro) e, para cada uma, o que o usuário vê e o que pode fazer em seguida. Só depois escreva as
regras que o garantem.

Modele as ameaças antes do código. Para cada ponto de entrada planejado, responda os 7 itens da
varredura de `docs/specs/README.md` e transforme cada resposta em regra testável, por exemplo:

- o PIN não aparece em log nem em mensagem, e é limpo da memória ao fim da operação;
- erro de PIN interrompe a operação, sem nova tentativa automática;
- o documento assinado é o que estava em exibição, e as assinaturas anteriores continuam válidas;
- a requisição só sai para o host configurado, e a resposta acima de um tamanho é recusada;
- o programa não sobrescreve arquivo sem perguntar.

Esses requisitos são regras comuns, com o prefixo da capacidade e sem `-SEG-`: o código ainda não
existe, logo não são falha publicada.

### 3. Dúvidas

Quando a decisão pede execução ou correção em seguida, apresente as dúvidas uma por vez, cada uma
com a opção recomendada. Quando são muitas dúvidas de desenho, apresente uma lista única (número,
dúvida e recomendação), com destaque para as que têm consequência prática, e o responsável responde
só as que quer mudar. Registre a decisão na spec e só mude uma regra para `[acordado]` com
confirmação explícita dele. Pare antes de implementar enquanto houver dúvida que afete a
implementação.

### 4. Implementação

1. Escreva primeiro os testes dos requisitos de segurança.
2. Escreva os testes das regras contra o caso de uso, com dublês das portas e certificado gerado no
   próprio teste (como em `AssinaturaServiceTest`).
3. Implemente o caso de uso, depois os adaptadores, depois o controller fino.
4. Ligue cada teste à regra com `@Tag("<ID>")`.
5. Teste pelos degraus do `CLAUDE.md` ("Até onde testar"): durante a edição, só o teste da regra em
   mãos (`mvn -q test -Dgroups=<ID>`); no fim da parte, a suíte, uma vez.
6. Acrescente em `## Próxima versão` do `CHANGELOG.md`, se ele já existir, o que mudou para quem usa
   o programa.

### 5. Revisão de segurança do código escrito

Reaplique a varredura ao diff, não ao plano. Procure ponto de entrada que surgiu na implementação,
segredo que virou `String` ou foi para o log, requisição a host que não é o configurado, arquivo
gravado sem pergunta e regra que ficou no controller.

- Falha no código novo: corrija antes do commit e cubra com teste.
- Regra fora do caso de uso: mova-a para ele antes do commit.
- Falha no legado alcançado: registre-a como risco `-SEG-` e siga a seção `Publicação` de
  `docs/specs/README.md`. Risco Crítico confirmado é avisado ao responsável imediatamente.

### 6. Fechamento

1. Regras com teste passam a `[implementado]`. Atualize `Status`, `Última verificação`,
   `Código principal` e `Testes`.
2. Confira se toda evidência citada continua correta. No Java ela cita o símbolo
   (`caminho/Arquivo.java::Classe.metodo`); nos demais arquivos, a linha (`caminho/arquivo.fxml:12`).
3. Confira o `Quando ler:` do cabeçalho e a linha da spec no índice do `README.md`.
4. Rode `mvn -q test -Dtest=SpecsCheckTest` e resolva todos os achados. A funcionalidade só está
   pronta sem achados. Enquanto o `SpecsCheckTest` não existir (o `CLAUDE.md` diz, em "Em
   construção"), confira à mão, pela tabela de achados do `README.md`.
5. Liste para o responsável o que só se confere com certificado A1 ou token A3 de verdade, ou na
   tela: é ele quem valida.
6. Pare antes do commit. Não faça push, não mude a versão e não gere instalador.

## Com ultracode

Esta seção vale só quando uma mensagem do sistema confirmar que o ultracode está ligado. Sem essa
confirmação, ignore-a e não use workflow. Pergunta ou conversa não abre workflow, mesmo com o
ultracode ligado.

O ultracode autoriza o método, não o gasto. Valem os tetos do `CLAUDE.md` (seção "Consumo de agentes
e workflows"): `model` escrito em todo agente, no máximo 3 agentes por workflow, um workflow por
sessão, e a tabela do lançamento com o "ok" do responsável antes de cada um.

No máximo um workflow por fase, nunca um só da spec ao código: entre as fases ficam as decisões do
responsável. Funcionalidade que pede mais de um workflow é feita em mais de uma sessão.

- **1 e 2. Leitura e spec**: em linha. O código daqui cabe numa leitura, e a modelagem de ameaças é
  feita um ponto de entrada por vez.
- **3. Dúvidas**: sem workflow. Ficam com o responsável.
- **4. Implementação**: fora de workflow, ou num workflow com um único agente que edita. Nunca dois
  agentes com `mvn` no mesmo checkout.
- **5. Revisão de segurança**: um workflow sobre o diff, com até 3 lentes, um agente por lente
  (segredos em repouso e em uso; rede e arquivos; regra fora do caso de uso). Os achados são
  conferidos em linha, lendo o trecho. Agente que tenta refutar, só para achado Crítico ou Alto: um
  para o lote, e ele conta nos 3.
- **6. Fechamento**: fora de workflow.

Não conte com esta skill nem com as memórias nos agentes. O prompt de cada um diz o que vale na
fase: só leitura nas fases 1, 2 e 5 (sem editar arquivo do repositório, `git add` ou commit); não ler
`.pfx` nem credenciais; nada contra servidor de verdade; nunca `mvn package`, `mvn verify` nem os
perfis `deb` e `windows` dentro do checkout; não varrer o sistema de arquivos. Diz também a pergunta
única do agente, os arquivos que ele lê, o teto de 25 chamadas de ferramenta, com a ordem de parar
ali e devolver o que tem, e o arquivo, fora do repositório, em que ele grava os achados conforme
saem.

## Formato

```markdown
# <Domínio>: <capacidade>

Status: desejado
Última verificação: AAAA-MM-DD (commit `<hash>`)
Código principal: `<caminhos>` ou a criar
Testes: `<caminhos>` ou a criar
Quando ler: Antes de <o que se vai fazer>.

## Escopo
Pontos de entrada planejados, classes novas com o pacote e o padrão de cada uma, rotas do servidor
usadas, legado tocado.
## Fluxo
1. O usuário faz X. O sistema responde Y.
- E1 (passo 2). Erro: o que o usuário vê, como a tela fica e o que ele pode fazer. Regra: PREFIXO-004.
## Regras
- PREFIXO-001 [desejado] Regra em uma frase. Evidência: a criar, ou
  `caminho/Arquivo.java::Classe.metodo`.
## Requisitos de segurança
- PREFIXO-020 [desejado] O que é garantido, em que ponto de entrada. Item da varredura: 1.
## Riscos de segurança
Só para falhas encontradas no legado alcançado, no formato de `docs/specs/README.md`.
## Dúvidas
- D1. Contexto, opções e recomendação. Decisão: pendente.
## Fora do escopo
```

A seção `Fluxo` só entra em capacidade que o usuário opera pela tela.

## Ao terminar

Informe, nesta ordem: riscos encontrados no legado, requisitos de segurança e o teste que cobre cada
um, regras sem teste, dúvidas ainda abertas e o que ficou para o responsável validar com certificado
ou token de verdade.
