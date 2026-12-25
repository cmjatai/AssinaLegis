# Specs do AssinaLegis

Cada arquivo descreve uma capacidade: `docs/specs/<dominio>/<capacidade>.md`. Specs de comportamento
existente nascem com a skill `spec-legado`; specs de funcionalidade nova, com a skill `spec-nova`.
Este arquivo reúne as convenções comuns às duas, inclusive a varredura de segurança.

O código prova o comportamento, não a intenção: o que se lê no código é `[observado]`, e só vira regra
do sistema quando o responsável confirma.

## Índice

| Spec | Prefixo | Quando ler |
| --- | --- | --- |
| [infra/versionamento.md](infra/versionamento.md) | INF-VER | Antes de mexer na versão do `pom.xml`, no CI ou no `CHANGELOG.md`, e ao decidir gerar instalador. |
| [ux/mensagens.md](ux/mensagens.md) | UX-MSG | Antes de criar ou mudar mensagem, janela de aviso, confirmação, progresso ou texto de falha em qualquer tela. |

Toda spec tem uma linha aqui, com o `Quando ler:` do cabeçalho dela.

## Cabeçalho

```markdown
# <Domínio>: <capacidade>

Status: observado | desejado | acordado | implementado (ou combinação, explicada em uma linha)
Última verificação: AAAA-MM-DD (commit `<hash>`)
Código principal: `<caminhos>` ou a criar
Testes: `<caminhos>` ou nenhum
Quando ler: Antes de <o que se vai fazer>.
```

`Quando ler:` é obrigatório e é o último campo: uma frase de até 30 palavras, que começa por
"Antes de" ou "Ao" e diz o gatilho, sem resumir a spec.

As seções vêm nesta ordem, e as que não se aplicam ficam de fora: `Escopo`, `Fluxo`, `Regras`,
`Requisitos de segurança`, `Riscos de segurança`, `Dúvidas`, `Fora do escopo`.

## Marcadores

Regras:

- `[observado]`: veio da leitura do código. Não é regra aprovada.
- `[desejado]`: ainda não existe no código.
- `[acordado]`: confirmado explicitamente pelo responsável. Só mude para `[acordado]` com essa
  confirmação.
- `[implementado]`: foi acordado e tem teste.
- `[retirada]`: não vale mais. A entrada fica na spec, com uma frase: `Substituída por <ID>.` ou
  `Removida: <motivo>.` Não exige evidência, e nenhum teste ou código aponta para ela.

Uma regra `[observado]` pode ter teste de caracterização. Uma regra `[acordado]` com teste passa a
`[implementado]`.

Riscos de segurança (`-SEG-`):

- `[observado]`: por leitura do código.
- `[confirmado]`: por verificação local, sem escrita e sem credencial real.
- Não há marcador de corrigido: risco sanado sai da spec, conforme `Publicação`.

## IDs

- Prefixo do domínio e da capacidade, em maiúsculas, e três algarismos, como em `INF-VER-001`. O
  nome da capacidade pode ter algarismo (o prefixo de `assinatura/certificado-a3.md` é `ASS-A3`).
  Riscos usam o mesmo prefixo com `-SEG-`: `PREFIXO-SEG-001`. Cada spec usa um prefixo só, e cada
  prefixo pertence a uma spec.
- `PREFIXO` é reservado para exemplos neste arquivo e nas skills.
- IDs são estáveis: nunca reutilize nem renumere. Regra que deixa de valer recebe `[retirada]`; não a
  apague. IDs `-SEG-` apagados não são reutilizados no mesmo branch.
- Cada regra e cada risco descrevem um comportamento verificável, numa frase, e têm ao menos uma
  evidência.
- Diga como cada conclusão foi obtida quando não houve execução, por exemplo "por leitura do código".
- Todo risco Crítico ou Alto aponta para uma dúvida `D<n>` que pede a decisão de correção.

### Evidência

Escreva sempre o caminho inteiro, desde a raiz do repositório.

- **Arquivo Java**: cita o símbolo, que não muda quando o código se desloca. O símbolo começa pela
  classe que dá nome ao arquivo:
  - a classe: `src/main/java/br/leg/go/jatai/assinalegis/TokenService.java::TokenService`;
  - um método, pelo nome, sem a assinatura: `...TokenService.java::TokenService.getKeyStore`;
  - um campo ou constante: `...AssinaturaService.java::AssinaturaService.SCALE_FACTOR_PDF`;
  - o aninhado se junta por ponto:
    `...DocumentViewerController.java::DocumentViewerController.SignableItem.isSelected`.
  - Construtor, lambda e classe anônima não são símbolo: cite a classe ou o método que os contém.
    Método com sobrecarga vale se uma das formas existir; diga na regra de qual se fala.
- **Demais arquivos** (FXML, CSS, `pom.xml`, `.properties`, shell, YAML, `module-info.java`): cita a
  linha, `src/main/resources/br/leg/go/jatai/assinalegis/main.fxml:12` ou `pom.xml:255-297`.

## Fluxo

Spec de capacidade que o usuário opera pela tela traz a seção `Fluxo`, antes das regras: o caso de uso
do começo ao fim, como o usuário o percorre.

```markdown
## Fluxo
1. O usuário faz X. O sistema responde Y.
2. ...
- A1 (passo 2). Caminho alternativo: o que muda e onde volta ao principal.
- E1 (passo 3). Erro: o que o usuário vê, em que estado a tela fica e o que ele pode fazer em seguida.
  Regra: PREFIXO-012.
```

- Toda saída do fluxo é descrita: sucesso, cancelamento e cada erro.
- Para cada saída, a spec responde: o usuário fica sabendo o que aconteceu? Fica sabendo o que fazer
  agora? O que ele tinha feito até ali se perde?
- Na spec de legado, saída que deixa o usuário sem resposta a uma dessas perguntas vira dúvida `D<n>`,
  com a marca `[fluxo]`. Mensagem que só repete o texto técnico do erro conta como falta de resposta.
- O fluxo conta a história; a regra é que vale. Todo comportamento do fluxo que precisa ser garantido
  tem regra com ID, e o passo a cita.

## Ligação com os testes

Cada teste aponta a regra que cobre com `@Tag("<ID>")` do JUnit, no método ou na classe (a marca da
classe vale para todos os testes dela, inclusive os de classes `@Nested`). Um teste pode ter várias.

```java
@Test
@Tag("PREFIXO-003")
void assinaturaAnteriorContinuaValida() { ... }
```

`mvn -q test -Dgroups=PREFIXO-003` roda só os testes da regra. Marca que não tem o formato de ID
(`@Tag("lento")`) é livre e não conta como ligação.

## Checagem

O `SpecsCheckTest` (`src/test/java/br/leg/go/jatai/assinalegis/specs/`) cruza as specs com os testes e
com as referências a IDs no repositório. Ele roda em todo `mvn test`, sozinho com
`mvn -q test -Dtest=SpecsCheckTest`, e no CI. Falha se houver achado, e uma spec só está pronta sem
achados.

| Código | Achado |
| --- | --- |
| SPEC-DUP | ID definido mais de uma vez |
| SPEC-FMT | ID fora do formato, ou marcador ausente ou inválido |
| SPEC-PREFIXO | Spec com mais de um prefixo, prefixo usado em duas specs, ou o prefixo reservado `PREFIXO` |
| SPEC-CAB | Falta uma linha do cabeçalho, `Quando ler:` está vazio, ou um caminho de `Código principal:` ou `Testes:` não existe |
| SPEC-IND | Spec sem linha no índice deste arquivo, ou linha do índice sem spec |
| SPEC-EVID | Regra sem evidência (exceto `[retirada]` e, com "a criar", `[desejado]` e `[acordado]`), ou evidência em arquivo inexistente, em linha além do fim dele, em símbolo que a classe não tem, ou na forma trocada (linha em arquivo Java, símbolo nos demais) |
| SPEC-SEG | Risco `-SEG-` no `main`, num PR para ele ou em qualquer execução no CI; ou risco Crítico ou Alto sem dúvida `D<n>` existente |
| TEST-ORFAO | Teste ligado a ID que não existe |
| TEST-FALTA | Regra `[implementado]` sem teste ligado |
| TEST-STATUS | Teste ligado a regra `[acordado]`, `[desejado]`, `[retirada]` ou a risco `-SEG-` |
| TEST-CAB | Arquivo de teste que liga IDs da spec, mas não está em `Testes:` (arquivo ou diretório) |
| REF-ORFA | Referência a ID inexistente em código, comentário ou documento |
| REF-RETIRADO | Referência a regra `[retirada]` fora de `docs/specs` |

Como a checagem lê:

- Uma regra é a linha `- ID [marcador]` ou `| ID [marcador] |`, mais as linhas indentadas que a
  seguem. Linhas dentro de blocos de código não contam. Nas seções `Regras`, `Requisitos de segurança` e
  `Riscos de segurança`, a linha `- ID` sem marcador também é lida, e acusada.
- A evidência é o que vem entre crases depois de `Evidência:`. Numa tabela, vale a linha inteira.
- No cabeçalho, o caminho num trecho com "a criar" não é conferido. O trecho vai até o ponto e vírgula.
- O símbolo da evidência é conferido na classe compilada, por reflexão: tipo, método, campo e tipo
  aninhado, de qualquer visibilidade.
- Nas referências, as abreviações `PREFIXO-003, 004 e 010` e `PREFIXO-003 a 006` contam com o prefixo
  do ID completo. Num intervalo, só as pontas são checadas.
- ID com o prefixo reservado `PREFIXO`, ou com prefixo que nenhuma spec usa, é ignorado nas
  referências e nas marcas de teste.

A checagem não diz se o símbolo ou a linha citada ainda mostra o que a regra afirma, nem se o teste
cobre de fato a regra. Isso continua sendo revisão humana.

## Leitura

As specs daqui são pequenas: quem vai alterar uma capacidade lê a spec dela inteira, e mais nenhuma.
Para uma regra citada por ID, `grep -rn "<ID>" docs/specs`.

## Varredura de segurança

O AssinaLegis guarda e usa o que permite assinar em nome de alguém. A varredura olha o que a
capacidade toca na máquina do usuário e o que ela troca com o servidor. Não é auditoria do sistema
inteiro: achado fora do recorte entra com uma evidência e a marca `fora do recorte`, sem aprofundar.

Quem pode agir contra o usuário: outro usuário da mesma máquina, outro programa rodando como o próprio
usuário, quem está na rede entre o cliente e o servidor, o servidor configurado (por engano, por má-fé
ou comprometido), quem entrega um PDF e quem entrega o instalador.

Para cada ponto de entrada (ação do usuário na tela, resposta do servidor, arquivo aberto, certificado
ou token carregado, configuração lida, script de instalação), responda:

1. **Segredos em repouso**: senha de certificado, PIN, senha de login e token da API ficam gravados em
   algum lugar (preferências, arquivo, registro do Windows, log)? Em que formato, e quem consegue ler?
   O que continua gravado depois do logout ou da desinstalação?
2. **Segredos em uso**: por onde o segredo passa em memória, e por quanto tempo (`String` não se apaga;
   `char[]` sim)? Ele aparece em log, mensagem de erro, rastro de exceção, título de janela ou arquivo
   de debug? O modo debug grava ou mostra algo que o modo normal não mostra?
3. **Integridade da assinatura**: o que é assinado é exatamente o que o usuário viu e escolheu
   (documento, página, versão do arquivo)? Assinaturas anteriores continuam válidas? O programa confere
   validade, cadeia e finalidade do certificado antes de afirmar algo sobre a assinatura? Havendo mais
   de um certificado, o usuário escolhe qual? O texto do carimbo afirma algo que o código não conferiu?
4. **Token e PKCS#11**: quantas tentativas de PIN uma ação do usuário pode gastar? De onde vem a
   biblioteca carregada (lista fixa, caminho escolhido, caminho gravado), e ela roda dentro do processo?
   A sessão do token é encerrada ao fim do uso? A chave fica utilizável depois que a operação termina?
5. **Rede**: a URL configurada pode ser `http`? Para que hosts vão a senha de login e o token da API,
   e algum deles é escolhido pela resposta do servidor? URL vinda do servidor (arquivo, imagem) é
   buscada sem conferir esquema e host? Certificado TLS inválido é aceito? Há tempo limite e limite de
   tamanho na resposta?
6. **Arquivos**: PDF e imagem de origem não confiável são lidos por qual biblioteca, com que limites?
   Onde o programa grava, com que nome e permissão, e sobrescreve sem perguntar? Nome de arquivo vindo
   do servidor ou do documento entra em caminho? Sobra arquivo temporário com conteúdo do usuário?
7. **Distribuição**: as dependências têm falha conhecida na versão usada? O que o instalador executa
   como administrador (`postinst`, `prerm`, MSI), e com que entrada? O usuário tem como conferir que o
   instalador é o nosso? O que o build baixa e executa?

Confirme falhas só na máquina de desenvolvimento, sem escrita fora de pasta temporária, com
certificado de teste gerado na hora e servidor de mentira. Nunca com certificado, token ou PIN reais,
e nunca contra o portal de produção.

### Severidade

- **Crítica**: um terceiro obtém meios de assinar em nome do usuário (chave, PIN ou senha de
  certificado), faz o programa assinar conteúdo diferente do exibido, ou executa código na máquina do
  usuário.
- **Alta**: um terceiro obtém credencial do servidor ou age no servidor em nome do usuário; o programa
  afirma sobre a assinatura algo que não conferiu; o programa bloqueia o token ou destrói arquivo do
  usuário.
- **Média**: segredo que permanece além do necessário sem estar ao alcance direto de terceiro,
  vazamento de metadado, proteção que depende só de configuração do usuário, dependência com falha
  conhecida sem caminho de exploração apontado.
- **Baixa**: falta de defesa em profundidade.

Crítica e Alta têm entrada completa. Média e Baixa cabem em uma linha:

```markdown
- PREFIXO-SEG-001 [Crítica] [observado] Quem alcança o quê, por qual caminho. Evidência:
  `caminho/Arquivo.java::Classe.metodo`. Impacto: o que vaza ou quebra. Mitigação existente: qual, ou
  nenhuma. Como foi obtido: leitura ou verificação local. Decisão: D<n>.
```

Sem achados, escreva em `Riscos de segurança` "Nenhum risco encontrado nos itens 1 a 7", com a data.

### Publicação

O repositório é público, e o programa está instalado em máquinas que não atualizamos. Uma spec com
risco em aberto é, ela mesma, uma exposição, e continua sendo até o usuário instalar a correção:

- Escreva-a num branch próprio, `<dominio>-<capacidade>`, e faça commits só nele. O branch nunca vai ao
  repositório público, por push, PR nem merge: só ao repositório interno, que é privado (remoto
  `interno`), e quem envia é o responsável. O que vale para a entrada `-SEG-` vale para a regra
  `[observado]` que descreve o mesmo comportamento: as duas ficam no branch. Avise o responsável de que a spec só pode ir para o `main`
  junto com a correção.
- Não descreva o risco em mensagem de commit, issue, PR, `CHANGELOG.md`, `CLAUDE.md` nem `README.md`.
- Não transcreva valores de segredo, tokens, dados pessoais reais nem passo a passo pronto. Descreva o
  vetor em uma frase.
- Ao confirmar um risco Crítico, avise o responsável imediatamente, sem esperar o fim da spec.
- Branch novo se aponta para o repositório interno com `git config branch.<branch>.pushRemote interno`.
  Até o responsável enviá-lo, ele não tem cópia fora da máquina: diga isso a ele.
- O registro do risco não chega ao `main`, nem depois de sanado. Antes de o branch entrar, apague a
  entrada `-SEG-` e a dúvida ligada a ela, e descreva o comportamento corrigido como regra comum
  `[implementado]`, sem citar a falha anterior. O histórico do branch também não vai: a entrada no `main`
  é num commit só (`git merge --squash`). A mensagem do commit e a entrada do `CHANGELOG.md`
  também descrevem a regra nova, não a falha.
- O teste que cobre a correção também vai para o `main`. Dê a ele nome, comentários e mensagens de
  assert neutros, que descrevam o comportamento esperado e não o ataque. Por exemplo,
  `tokenSoVaiAoHostConfigurado`, e não `tokenNaoVazaParaOutroHost`.
- A correção de risco Crítico ou Alto só protege quem instalar a versão nova: ao levá-la ao `main`,
  lembre o responsável de que a publicação do instalador é decisão dele
  ([infra/versionamento.md](infra/versionamento.md)).

Requisitos de segurança de funcionalidade nova, escritos antes do código, não são falha em produção:
são regras comuns, sem `-SEG-`, e vão ao `main` normalmente (veja a skill `spec-nova`).
