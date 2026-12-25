# UX: mensagens

Status: acordado (regras, textos padrão e dúvidas confirmados pelo responsável em 2026-12-25)
Última verificação: 2026-12-25 (commit `95e95fb`)
Código principal: a criar, no subpacote `ui`
Testes: a criar
Quando ler: Antes de criar ou mudar mensagem, janela de aviso, confirmação, progresso ou texto de falha em qualquer tela.

## Escopo

O que o programa diz ao usuário em cada tipo de saída, onde e com que forma, em todas as telas. O texto de cada caso é
da spec da capacidade, que usa as peças, os lugares e os textos padrão daqui.

A `Falha`, a `Situacao`, o `ResultadoDoLote` e os avisos são os do contrato (`docs/arquitetura.md`, "Erro" e "Trabalho em
segundo plano"). O texto da falha é escolhido por `ui.TextoDaFalha`, e o progresso vem de `ui.Execucao`. As peças moram
em `ui`; o nome e o padrão da classe de cada uma são propostos por quem a implementar.

Não há seção de fluxo: esta spec não é um caso de uso, e serve aos fluxos das outras.

## Regras

### Forma

- UX-MSG-001 [acordado] A mensagem de falha diz, nesta ordem, o que houve, o que ficou feito e o que não ficou, e o que
  fazer agora. Se nada foi feito, diz isso ("Nada foi assinado."); se o programa não tem como saber, como no envio que
  ficou sem resposta, também diz, e indica onde conferir. Evidência: a criar.
- UX-MSG-002 [acordado] O texto técnico do erro vai para o log, e a tela mostra o texto da `Falha`. Evidência: a criar.
- UX-MSG-003 [acordado] A mensagem é escrita em português simples, em frases curtas, sem culpar o usuário e sem sigla ou
  termo técnico que ela não explique. "PDF" e "PIN" dispensam explicação, e "token" é só o aparelho do certificado: o
  acesso ao servidor se chama "acesso". Evidência: a criar.

### Lugar

- UX-MSG-004 [acordado] Cada mensagem aparece no lugar que a tabela "Onde a mensagem aparece" manda, e num só.
  O estado mostrado no item e no rodapé não conta como mensagem. Evidência: a criar.
- UX-MSG-005 [acordado] O erro no que o usuário preencheu aparece na janela do formulário, que continua aberta com o que
  foi digitado; só a senha é limpa. O PIN incorreto é exceção: a janela de erro encerra a operação, e o usuário recomeça
  por "Assinar". Decisão: D4. Evidência: a criar.
- UX-MSG-006 [acordado] A área da lista e a do PDF, quando não têm o que mostrar, dizem se o conteúdo está carregando,
  se não existe ou se falhou, com o motivo e o que fazer. Evidência: a criar.
- UX-MSG-007 [acordado] O rodapé mostra o estado atual do programa, e a falha que não aparece em outro lugar da tela
  acende um sinal no botão "Ver Log", que se apaga quando o log é aberto. Evidência: a criar.
- UX-MSG-008 [acordado] Cancelar não é falha: a operação termina sem janela, e o cancelamento fica no log. Evidência: a
  criar.

**Onde a mensagem aparece** (vale a primeira linha que servir):

| Situação | Lugar |
| --- | --- |
| O programa precisa de uma decisão para seguir | Janela de confirmação |
| O valor de um campo não serve, menos o PIN (UX-MSG-005) | Junto do campo |
| O pedido feito num formulário falhou, e a causa não é de um campo só | Na janela do formulário, acima dos botões |
| Um lote terminou ou parou | Janela de resultado |
| O conteúdo da lista ou da página está carregando, não existe ou falhou, ou um clique ali não é permitido | Na própria área |
| O estado é de um item da lista: carregando, sem PDF, falhou, assinado, enviado, salvo | No item |
| O que o usuário pediu não pôde ser feito, não pôde começar ou terminou com ressalva | Janela de erro ou aviso |
| Há trabalho em curso | Progresso |
| Falha em algo que o usuário não pediu, e que não o impede de trabalhar | Sinal no botão "Ver Log" |
| Estado atual: pronto, conta em uso, operação em curso | Rodapé |

### Peças

- UX-MSG-009 [acordado] Cada peça é a mesma em todas as telas e traz ao menos o conteúdo da tabela "Conteúdo mínimo das
  peças". Evidência: a criar.
- UX-MSG-010 [acordado] Assinar, enviar e salvar terminam na janela de resultado, tenham dado certo todos os itens,
  parte deles ou nenhum. Ela dá o número de feitos, cada item não feito com o motivo, os avisos e o próximo passo.
  Carregar arquivos só a abre se algum ficou de fora ou já estava na lista. Decisão: D8. Evidência: a criar.
- UX-MSG-011 [acordado] Antes de assinar e antes de enviar, o programa pede confirmação uma vez por lote, e não por
  documento. Evidência: a criar.
- UX-MSG-012 [acordado] A ação que descartaria documento assinado ainda não enviado nem salvo pede confirmação antes,
  seja atualizar, remover, limpar, trocar de modo, de conta ou de servidor, ou fechar o programa. Evidência: a criar.
- UX-MSG-013 [acordado] Entrar, buscar a lista, carregar, assinar, enviar e salvar mostram o progresso, com os botões
  desativados até o fim; em lote, só o botão "Parar" fica ativo, e o que não foi tentado aparece no resultado.
  Decisão: D6. Evidência: a criar.
- UX-MSG-014 [acordado] Fechar o programa com trabalho em curso pergunta entre continuar e parar depois do item atual;
  quem para vê o resultado antes de o programa fechar. Evidência: a criar.
- UX-MSG-015 [acordado] A janela de erro e a de resultado com item não feito têm o botão "Ver Log", que abre o log.
  Evidência: a criar.
- UX-MSG-016 [acordado] Se o programa não consegue iniciar, a janela de erro traz o que fazer e o detalhe técnico (versão, data e
  hora, tipo do erro e caminho do arquivo de log); se o navegador não abre, traz o endereço. Nos dois casos há o botão
  "Copiar". Decisão: D7. Evidência: a criar.

**Conteúdo mínimo das peças**:

| Peça | Serve a | Conteúdo mínimo | Botões |
| --- | --- | --- | --- |
| Resultado do lote | Assinar, enviar, salvar; carregar, quando algum arquivo fica de fora ou já estava na lista | Quantos foram feitos, do total pedido; cada item não feito, com o motivo; à parte, os não tentados, com a falha que parou o lote; os avisos; quantos assinados ficaram de fora por não estarem marcados; a pasta, ao salvar; o próximo passo | "Fechar" e, com item não feito, "Ver Log" |
| Confirmação de assinar | Certificado A1 e A3 | Titular e validade do certificado; quantos documentos; quantos sem lugar marcado para o carimbo; quantos não foram abertos | "Assinar" e "Cancelar" |
| Confirmação de enviar | Envio ao PortalCMJ | Quantos documentos vão; quantos assinados ficam de fora | "Enviar" e "Cancelar" |
| Confirmação de descartar | Todo caso da UX-MSG-012 | Quantos assinados se perdem; o que fazer para guardá-los | O verbo da ação ("Descartar", "Remover") e "Voltar" |
| Saída com trabalho em curso | Fechar a janela e "Sair" do menu | O que está em curso e em que item | "Continuar" e "Parar depois deste item" |
| Progresso | Todo caso da UX-MSG-013 | O que está sendo feito ("Assinando"); em lote, o item e o total ("3 de 10") | Em lote, "Parar" |
| Erro ou aviso | Operação que falhou antes do primeiro item, operação de um item só, pedido sem nada a fazer, ressalva | No título, a ação que não foi feita ("Não foi possível assinar"), ou "Aviso"; no texto, as três partes da UX-MSG-001 | "Fechar"; no erro, "Ver Log" |

### Botões

- UX-MSG-017 [acordado] Em toda pergunta, cada botão traz o verbo do que faz ("Assinar", "Descartar"), e não "Sim", "Não"
  nem "OK". Evidência: a criar.
- UX-MSG-018 [acordado] Fechar a janela de uma pergunta, ou teclar Esc, vale como não fazer, e o botão da ação que perde
  trabalho nunca é o padrão, acionado por Enter. A confirmação de assinar não tem botão padrão. Decisão: D5. Evidência:
  a criar.

### Falhas

- UX-MSG-019 [acordado] A mesma falha tem o mesmo texto padrão em todas as telas, o da tabela "Falhas que atravessam
  telas". A spec da capacidade acrescenta o que ficou feito e o detalhe do caso, sem trocar a causa. Evidência: a criar.
- UX-MSG-020 [acordado] A mesma falha tem a mesma resposta em todo lote do programa: para, ou segue com os demais itens.
  Param o lote a falha de PIN, de chave ou de token, a credencial errada, a sessão vencida, a falta de conexão e o aviso
  de pedidos demais (429); não param a falha de um documento, a demora ou a recusa do servidor só nele, inclusive o
  defeito do servidor (5xx), a falta de memória e o erro inesperado. Decisão: D2 e D3. Evidência: a criar.
- UX-MSG-021 [acordado] Quando o acesso ao servidor vence, em qualquer tela, o programa avisa, abre o login e mantém o
  que já foi assinado. No meio de um lote, mostra primeiro o resultado, e o login ao fechá-lo. Decisão: D9. Evidência:
  a criar.

**Falhas que atravessam telas** (entre chaves, o que é preenchido na hora):

| Falha | No contrato | Para o lote? | O que houve | O que fazer agora |
| --- | --- | --- | --- | --- |
| Sem conexão | `SemConexao` | sim | "Não foi possível falar com o servidor." | "Confira a internet e o endereço do servidor nas Configurações e tente de novo." |
| Servidor demorou | `ServidorDemorou` | não | "O servidor demorou demais para responder: {documento}." | "Tente de novo em alguns minutos." No envio: "Antes de repetir, confira no PortalCMJ se o documento chegou." |
| Servidor recusou | `ServidorRecusou` | não | "O servidor não aceitou o pedido: {documento}." | O da spec da capacidade, conforme o motivo da recusa |
| Pedidos demais (429) | `PedidosDemais` | sim | "O servidor recebeu pedidos demais e pediu para esperar." | "Aguarde alguns minutos e tente de novo." |
| Sessão vencida | `SessaoVencida` | sim | "O seu acesso ao servidor venceu." | "Entre de novo. O que já foi assinado continua na lista." |
| Usuário ou senha do servidor | `CredencialIncorreta` | sim | "Usuário ou senha incorretos." | "Confira os dois e tente de novo." |
| Senha do certificado A1 | `SenhaDoCertificadoIncorreta` | sim | "A senha não abriu o certificado." | "Confira a senha deste certificado e digite de novo." |
| Arquivo ilegível | `PdfIlegivel` | não | "Não foi possível ler o arquivo: {documento}. Ele pode estar incompleto ou danificado." | "Confira se ele abre em outro programa ou peça outra cópia." |
| Falta de memória | `FaltaDeMemoria` | não | "Faltou memória no computador para concluir: {documento}." | "Feche outros programas e tente de novo, com menos documentos por vez." |
| PIN incorreto | `PinIncorreto` | sim | "O token não aceitou o PIN." | "Confira o PIN antes de tentar de novo: novas tentativas erradas podem bloquear o token." |
| PIN bloqueado | `PinBloqueado` | sim | "O PIN do token está bloqueado." | "Tentar de novo não resolve. Procure quem emitiu o certificado para desbloquear o token." |
| PIN vencido | `PinVencido` | sim | "O PIN do token venceu." | "Troque o PIN no programa que acompanha o token e assine de novo." |
| Chave ou token | nome a fixar na spec do certificado | sim | O da spec do certificado | O da spec do certificado |
| Erro inesperado | `Inesperada` | não | "Um erro inesperado impediu de concluir: {documento}." | "Tente de novo. Se repetir, avise o suporte: o contato está em Ajuda, Sobre." |

Na falha que não é de um documento, o texto sai sem a parte `: {documento}`.

## Requisitos de segurança

Dos itens da varredura, a mensagem toca o 2 (segredos em uso), o 4 (token) e o 6 (nome que vem de fora).

- UX-MSG-022 [acordado] PIN incorreto, bloqueado e vencido têm mensagens diferentes, a do incorreto avisa que novas
  tentativas podem bloquear o token, e o programa não envia o PIN outra vez por conta própria. Item da varredura: 4.
  Evidência: a criar.
- UX-MSG-023 [acordado] PIN, senha, token de acesso, cabeçalho de autenticação e corpo de resposta do servidor não
  aparecem em mensagem, em título de janela nem no que o botão "Copiar" leva. Item da varredura: 2. Evidência: a criar.
- UX-MSG-024 [acordado] Nome de documento, de titular e de pasta entra na mensagem como texto puro, sem quebra de linha
  e cortado em 100 caracteres, com reticências. Item da varredura: 6. Evidência: a criar.

## Dúvidas

- D1. O contrato dava nome a quatro falhas (`PinBloqueado`, `PdfIlegivel`, `FaltaDeMemoria` e `Inesperada`) e descrevia
  as outras sem nome. Opções: (a) fixar já os nomes, no estilo dos existentes: `SemConexao`, `ServidorDemorou`,
  `ServidorRecusou`, `SessaoVencida`, `PinIncorreto` e `PinVencido`, ficando os de chave e token para a spec do
  certificado; (b) deixar cada nome para quem implementar primeiro. Recomendação: (a), porque a mesma falha serve a várias
  telas. Decisão: (a), em 2026-12-25.
- D2. A credencial errada não estava no contrato: nem a do servidor, nem a senha do certificado A1. Opções: (a) duas falhas,
  uma para cada, e as duas param o lote; (b) uma só, com o texto escolhido pela tela. Recomendação: (a): o que o usuário
  corrige é diferente, e o texto sai da falha, e não da tela. As duas acontecem antes do primeiro item, e a resposta
  "para" só completa o tipo. Decisão: (a), em 2026-12-25.
- D3. A recusa que não é do documento: o servidor diz que está com defeito (5xx) ou que recebeu pedidos demais (429).
  Opções: (a) o 5xx não para, como resposta àquele documento, e o 429 para, porque vale para os pedidos seguintes;
  (b) os dois param; (c) nenhum para. Recomendação: (a), com o 429 como falha própria. Decisão: (a), em 2026-12-25.
- D4. Depois do PIN incorreto: (a) a janela de erro encerra a operação, e o usuário recomeça por "Assinar"; (b) o campo do
  PIN volta na hora, com a mensagem nele, como na senha do A1. Recomendação: (a): cada tentativa pode custar o token, e
  recomeçar dá tempo de conferir o PIN. Decisão: (a), em 2026-12-25.
- D5. O botão padrão da confirmação de assinar: (a) nenhum, e Enter não faz nada; (b) "Assinar"; (c) "Cancelar".
  Recomendação: (a): a janela abre logo depois da do PIN, que se fecha com Enter, e uma tecla repetida não deve assinar.
  Decisão: (a), em 2026-12-25.
- D6. O contrato permite parar o lote entre um item e outro. O progresso deve oferecer isso, ou só a saída do programa?
  Opções: (a) botão "Parar" no progresso de todo lote, ativo enquanto os demais estão desativados; (b) só ao sair.
  Recomendação: (a), com o resultado mostrando os não tentados. Decisão: (a), em 2026-12-25.
- D7. O detalhe técnico da janela de quem não conseguiu iniciar: pelo contrato, o rastro da exceção só vai ao arquivo de
  log. Opções: (a) versão, data e hora, nome do tipo do erro e caminho do arquivo de log; (b) o rastro inteiro.
  Recomendação: (a), que respeita o contrato e basta ao suporte para achar o registro. Decisão: (a), em 2026-12-25.
- D8. Ao carregar arquivos: (a) a janela de resultado só abre se algum ficou de fora, com o motivo, ou já estava na lista;
  (b) abre sempre. Recomendação: (a): com todos carregados, a própria lista é a resposta. Decisão: (a), em 2026-12-25.
- D9. O acesso vence no meio de um envio: há um resultado a mostrar e um login a abrir. Opções: (a) primeiro o resultado,
  com a sessão vencida como motivo da parada, e o login ao fechá-lo; (b) primeiro o login. Recomendação: (a): uma janela
  por vez, e o usuário sabe o que falta enviar antes de entrar. Decisão: (a), em 2026-12-25.

## Fora do escopo

- O texto de cada caso, inclusive o da recusa do servidor por motivo e o das falhas de certificado: spec da capacidade.
- Cores, fontes, tamanhos e acessibilidade das janelas.
- O formato, o lugar e o prazo do arquivo de log (`docs/arquitetura.md`, "Log").
- As mensagens do instalador.
