# Infra: versionamento

Status: acordado e implementado (regras e dúvidas confirmadas em 2026-12-25; implementadas as marcadas)
Última verificação: 2026-12-25 (commit `0845a04`)
Código principal: `pom.xml`, `CHANGELOG.md`, `.github/workflows/ci.yml`
Testes: `src/test/java/br/leg/go/jatai/assinalegis/VersaoTest.java`,
`src/test/java/br/leg/go/jatai/assinalegis/CiWorkflowTest.java`
Quando ler: Antes de mexer na versão do `pom.xml`, no CI ou no `CHANGELOG.md`, e ao decidir gerar instalador.

## Escopo

Quando a versão do AssinaLegis avança, onde ela mora, o que o CI confere e marca, e o que separa gerar
um instalador de publicá-lo, inclusive o que acompanha a versão publicada e o JDK que gera os instaladores.

Ponto de partida, em 2026-12-25: a versão publicada era a 1.2.0 (tag `v1.2.0`), não havia CI, e a versão
estava escrita em três lugares do `pom.xml`.

## Regras

### Versão

- INF-VER-001 [acordado] A versão só muda quando o responsável decide gerar o instalador (`.deb` e
  `.msi`). Branch levado ao `main` não muda a versão. Evidência: a criar.
- INF-VER-002 [acordado] Por enquanto a versão avança só na terceira casa, de um em um: depois da 1.2.0
  vem a 1.2.1, depois a 1.2.2, e assim por diante. Evidência: a criar.
- INF-VER-003 [acordado] A terceira casa não zera nem tem teto (depois da 1.2.9 vem a 1.2.10). A
  primeira e a segunda casa só mudam por decisão do responsável. Evidência: a criar.
- INF-VER-004 [implementado] A versão mora só no `<version>` do `pom.xml`, com três números e sem sufixo
  (`-SNAPSHOT` não é usado: o `jpackage` só aceita números). Evidência: `pom.xml:9`.
- INF-VER-005 [implementado] Todo outro lugar que mostra a versão a lê de `${project.version}`: o
  `appVersion` dos perfis `deb` e `windows` e o `app.version` do `application.properties`. Evidência:
  `src/main/resources/application.properties:2`, `pom.xml:367`, `pom.xml:434`.
- INF-VER-006 [acordado] Entre um instalador e o seguinte, o `main` leva o número do último instalador
  gerado. Decisão: D2. Evidência: a criar.
- INF-VER-007 [acordado] O avanço é um commit próprio no `main`, que só muda a versão e o
  `CHANGELOG.md`, feito com `mvn versions:set -DnewVersion=<versão> -DgenerateBackupPoms=false`.
  Evidência: a criar.

### Registro de mudanças

- INF-VER-010 [implementado] O `CHANGELOG.md` começa pela seção `## Próxima versão`. Cada branch que entra
  no `main` acrescenta ali o que mudou, em linguagem de quem usa o programa. Evidência:
  `CHANGELOG.md:1`.
- INF-VER-011 [acordado] No commit do avanço, a seção `## Próxima versão` vira `## <versão>
  (AAAA-MM-DD)` e uma nova `## Próxima versão`, vazia, entra acima dela. Evidência: a criar.
- INF-VER-012 [implementado] Um teste falha quando a versão do `pom.xml` não é a da primeira seção
  numerada do `CHANGELOG.md`. Evidência: `pom.xml:9`, `CHANGELOG.md:5`,
  `src/test/java/br/leg/go/jatai/assinalegis/VersaoTest.java::VersaoTest.primeiraSecaoNumeradaEAVersaoDoPom`.

### Entrada no `main`

- INF-VER-020 [acordado] O branch entra no `main` como um commit só (squash). Decisão: D1. Evidência: a
  criar.
- INF-VER-021 [acordado] Antes de entrar, a suíte (`mvn -B test`) passa no branch já atualizado com o
  `main`. Evidência: a criar.

### CI

- INF-VER-030 [implementado] O CI roda `mvn -B verify`, em Linux, com o JDK da versão do projeto, a cada
  push, em qualquer branch, e a cada PR para o `main`. O PR não é exigido: o branch é conferido no push.
  Decisão: D5. Evidência:
  `.github/workflows/ci.yml:5`, `.github/workflows/ci.yml:31`, `.github/workflows/ci.yml:33`.
- INF-VER-031 [implementado] No push no `main`, depois de o `verify` passar, o CI cria a tag `v<versão>`
  no commit que entrou, se ela ainda não existe. Com a versão parada, a tag já existe e nada é criado.
  Versão lida que não seja `<número>.<número>.<número>` faz o job da tag falhar, com o valor recebido no
  log, sem criar tag.
  Evidência:
  `.github/workflows/ci.yml:45`, `.github/workflows/ci.yml:46`, `.github/workflows/ci.yml:57`,
  `.github/workflows/ci.yml:61`.
- INF-VER-032 [implementado] O CI não gera nem publica instalador. Evidência:
  `.github/workflows/ci.yml:33`.

### Instalador

- INF-VER-040 [acordado] O instalador é gerado a partir do commit da tag, com a árvore limpa e com
  `clean` no comando do Maven. Evidência: a criar.
- INF-VER-041 [acordado] Nenhum instalador é publicado sem validação manual de uma assinatura com
  certificado A1 e de duas assinaturas seguidas com token A3, no `.deb` e no `.msi` gerados para
  aquela versão. Evidência: a criar.
- INF-VER-042 [acordado] Instalador que não passa na validação não é publicado, e o número dele não é
  reaproveitado: a correção sai com o número seguinte. O publicado pode saltar números. Evidência: a
  criar.
- INF-VER-043 [acordado] Correção urgente do instalador publicado sai de um branch aberto na tag dele,
  recebe o próximo número livre e entra também no `main`. Decisão: D3. Evidência: a criar.
- INF-VER-044 [acordado] O texto de cada versão publicada traz o SHA-256 de cada instalador. Evidência:
  a criar.
- INF-VER-045 [acordado] O texto de cada versão publicada traz o fornecedor e a versão do JDK que gerou os
  instaladores. Evidência: a criar.
- INF-VER-046 [acordado] O `.deb` e o `.msi` da mesma versão saem do mesmo JDK 21, de mesmo fornecedor e
  mesma versão, na correção mais recente. Evidência: a criar.

## Requisitos de segurança

- INF-VER-050 [implementado] O workflow do CI tem permissão só de leitura no repositório; apenas o job que
  cria a tag tem permissão de escrita, e ele só roda em push no `main`. Item da varredura: 7.
  Evidência:
  `.github/workflows/ci.yml:12`, `.github/workflows/ci.yml:50`.
- INF-VER-051 [implementado] O CI usa o gatilho `pull_request`, nunca `pull_request_target`: código de PR
  vindo de fork não roda com permissão de escrita nem com segredo. Item da varredura: 7. Evidência:
  `.github/workflows/ci.yml:8`.
- INF-VER-052 [implementado] O CI não usa segredo além do `GITHUB_TOKEN` da própria execução. Item da
  varredura: 7. Evidência:
  `.github/workflows/ci.yml:65`.

## Dúvidas

- D1. Como o branch entra no `main`. Opções: squash, que deixa um commit por branch e o histórico do
  `main` legível (recomendado, é o que se faz no PortalCMJ); ou merge comum, que guarda os commits do
  branch. Decisão: squash (2026-12-25).
- D2. Que número o `main` leva entre dois instaladores. Opções: o do último instalador gerado, sem
  mexer no `pom.xml` (recomendado: é o mais simples e não toca nos perfis `deb` e `windows`); ou o do
  próximo com `-SNAPSHOT`, que distingue o programa em desenvolvimento do publicado, mas obriga a tirar
  o sufixo para o `jpackage`. Consequência da recomendação: um programa rodado do `main` mostra o número
  do último instalador, mesmo já sendo diferente dele. Decisão: o número do último instalador
  gerado, sem `-SNAPSHOT` (2026-12-25).
- D3. Correção urgente enquanto o `main` está à frente do instalador publicado. Recomendação: a regra
  INF-VER-043. A alternativa é publicar a correção só depois de validar tudo o que o `main` acumulou,
  o que atrasa a correção. Decisão: a recomendação (2026-12-25).
- D4. Versão das actions do GitHub no workflow. Opções: fixar pela versão maior (`@v4`), mais simples
  de manter (recomendado para começar); ou fixar pelo hash do commit, que protege contra troca do
  código da action, ao custo de atualizar à mão. Decisão: versão maior (2026-12-25).
- D5. Quando o CI confere um branch. Opções: só no PR para o `main`; ou em todo push, sem precisar de PR.
  Decisão: em todo push (2026-12-25).

## Fora do escopo

- Instaladores gerados pelo CI e release automática no GitHub.
- Assinatura do instalador.
- Atualização automática de dependências.
- A versão do Java e das dependências (tratada na spec `infra/empacotamento.md`, a escrever).
