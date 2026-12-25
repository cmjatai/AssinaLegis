# AssinaLegis

Assinador digital de PDF da Câmara Municipal de Jataí-GO. Aplicativo desktop JavaFX 21 em Java 21, com
Maven e módulo JPMS (`module-info.java`). Assina com certificado A1 (arquivo `.pfx`) ou A3 (token, por
SunPKCS11), com PDFBox e Bouncy Castle, em dois modos:

- **M1**: busca as proposições do usuário num servidor legislativo, assina e devolve o PDF assinado;
- **M2**: assina arquivos PDF locais.

É cliente de um servidor só, o **PortalCMJ**, que é nosso (`~/desenvolvimento/envs/cmj`).

O repositório é **público** (`cmjatai/AssinaLegis`). A produção é o branch `main`, e o instalador publicado
é o 1.2.0.

## Comandos

```bash
mvn -B test                                   # a suíte inteira: 191 testes, menos de 20 s
mvn -q test -Dtest=AssinaturaServiceTest      # uma classe de teste
mvn -q test -Dtest='ApiServiceTest#nomeDoTeste'   # um teste
mvn -q test -Dgroups=<ID>                     # os testes ligados a uma regra de spec (@Tag)
mvn -q test -Dtest=SpecsCheckTest             # a checagem das specs (docs/specs/README.md)
mvn -q test -Dtest=ArquiteturaTest            # o contrato de implementação (docs/arquitetura.md)
mvn javafx:run                                # roda o aplicativo (abre a janela)
mvn javafx:run -Dapp.debug.mode=true               # com o modo debug
# Os três abaixo gravam em dist/: no checkout, só a pedido (veja Armadilhas)
mvn -B clean package                          # JARs em target/ e o uber-JAR em dist/
mvn -B clean package -Pdeb                    # instalador .deb em dist/ (exige dpkg e fakeroot)
mvn -B clean package -Pwindows                # instalador .msi em dist/ (só no Windows, com o WiX)
mvn help:effective-pom -Pdeb                  # o pom que vale, para conferir mudança no pom.xml
# Só no avanço de versão (docs/specs/infra/versionamento.md)
mvn versions:set -DnewVersion=<versão> -DgenerateBackupPoms=false
```

## Até onde testar

| Degrau | Quando | Repetição |
| --- | --- | --- |
| 0. Compila: `mvn -q -B test-compile`; com spec, regra ou `@Tag` no diff, `mvn -q test -Dtest=SpecsCheckTest` | sempre | livre |
| 1. Foco: o teste da regra em mãos (`-Dtest=` ou `-Dgroups=`) | durante a edição | livre; é o único que se repete |
| 2. Suíte: `mvn -B test` | no fim de cada parte, antes do commit | uma vez |
| 3. Empacotamento: `-Pdeb` e a lista de `dpkg-deb -c` | só se o diff tocar `pom.xml`, `packaging/` ou `src/main/resources` | uma vez por branch |

- Guarde a saída inteira num arquivo e leia uma vez, sem cortar com `tail`.
- Depois de uma falha no degrau 2, corrija com o degrau 1 e rode de novo só o que falhou.
- `ConfigControllerTest` abre janelas de verdade (TestFX) e se pula sozinho sem tela (`DISPLAY`).
- Três testes de `TokenServiceTest` dependem de haver ou não biblioteca PKCS#11 instalada na máquina e
  se pulam conforme o caso: pulado não é falha.
- O `.msi` não se gera nem se confere no Linux. Mudança que o alcança espera o responsável, no Windows.

## Consumo de agentes e workflows

O limite de uso é do responsável e tem de durar a semana. Valem inteiras as regras de
`~/.claude/plans/REGRAS-DE-CONSUMO.md`; o resumo:

- Todo `agent()` de workflow e todo `Agent` leva o `model` escrito (`opus`, `sonnet` ou `haiku`): sem
  ele, o agente herda o modelo da sessão. Agente em Fable, só a pedido do responsável.
- Antes de lançar, mostre a tabela do lançamento (cada agente, o modelo, a pergunta única, os arquivos
  que vai ler e o teto de chamadas) e espere o "ok" do responsável para aquele lançamento.
- No máximo 3 agentes por workflow e um workflow por sessão. Cada agente tem uma pergunta, entradas
  enumeradas, até 25 chamadas de ferramenta e grava os achados em arquivo conforme saem.
- O trabalho vem em cartões pequenos, de `~/.claude/plans/assinalegis/cartoes-al<N>.md`, cada um com
  modelo e esforço rotulados. Um cartão por sessão; no lote sequencial, a sessão é só gerente.
- O que um script, um `grep` ou uma leitura curta responde, a sessão faz em linha.
- A primeira resposta da sessão diz o consumo previsto: quantos agentes, em que modelo, ou nenhum.

## Mapa do projeto

| Caminho | Conteúdo |
| --- | --- |
| `src/main/java/br/leg/go/jatai/assinalegis/` | Todo o código, num pacote só |
| `Launcher`, `App` | Entrada (`Launcher` é a `main` do JAR) e a janela principal |
| `MainController` | Janela principal: login e logout, log, abertura das configurações |
| `DocumentViewerController` | Lista de documentos (M1 e M2), visualizador de PDF, assinatura A1 e A3, envio |
| `ConfigController`, `ConfigService` | Tela e persistência das configurações (`java.util.prefs`), com observadores |
| `ApiService` | Cliente HTTP (OkHttp) do servidor legislativo |
| `TokenService` | Bibliotecas PKCS#11 e `KeyStore` do token A3 |
| `AssinaturaService` | Assinatura do PDF e imagem do carimbo |
| `src/main/resources/br/leg/go/jatai/assinalegis/` | `main.fxml`, `document_viewer.fxml`, `config.fxml`, `styles.css` |
| `src/main/resources/` | `application.properties` (filtrado pelo Maven) e ícones |
| `src/test/java/br/leg/go/jatai/assinalegis/` | Testes JUnit 5 e TestFX |
| `src/test/java/br/leg/go/jatai/assinalegis/specs/` | A checagem das specs (`SpecsCheckTest`), só de teste |
| `src/test/java/br/leg/go/jatai/assinalegis/arquitetura/` | A conferência do contrato de implementação (`ArquiteturaTest`), só de teste |
| `packaging/linux/` | `postinst` e `prerm` do `.deb` |
| `docs/specs/` | Specs: as regras do sistema |
| `docs/arquitetura.md` | Contrato de implementação: a forma do código novo ou refatorado |
| `.claude/skills/` | Skills `spec-legado`, `spec-nova` e `lote-assinalegis` |
| `dist/`, `target/` | Saída do build, fora do git |

## Convenções

- **Idioma**: comentários, mensagens de log e textos de tela em português do Brasil.
- **Camadas**: no legado, a regra está nos controllers e os serviços são Singleton com `getInstance()`;
  não a mova sem pedido. Código novo ou refatorado não cria Singleton nem método estático de serviço:
  organiza-se em classes com o padrão de projeto consagrado que melhor encaixa, cada uma com uma
  responsabilidade, recebendo as colaboradoras pelo construtor. O desenho proposto diz o padrão de cada
  classe. O contrato de implementação (`docs/arquitetura.md`) vale para todo código novo ou refatorado;
  mudança nele pede novo acordo com o responsável.
- **Tela**: `fx:controller` com `initialize()`; `fx:id` em camelCase. Os existentes misturam prefixo
  (`btnZoomIn`, `chkSelectAll`) e sufixo (`statusLabel`, `urlField`): siga o estilo da tela em que
  estiver mexendo. Componente JavaFX só se altera na thread da interface (`Platform.runLater`).
- **JPMS**: dependência nova pede `requires` em `module-info.java`.
- **Testes**: JUnit 5, no mesmo pacote da classe testada. O teste que cobre uma regra de spec leva
  `@Tag("<ID>")`. Certificado de teste é gerado no próprio teste, como em `AssinaturaServiceTest`.
- **Estilo**: Java 21 (records, pattern matching, sealed) onde deixar mais claro. Não reformate arquivo
  fora do escopo da tarefa.

## Compatibilidade com o PortalCMJ

- O cliente só usa rota, parâmetro e campo que o PortalCMJ oferece, registrados na spec `docs/specs/api/`.
- Mudança que precisa de rota nova nasce no PortalCMJ, com spec e teste lá, e só depois vem ao cliente.
  Tarefa que cruza os dois projetos abre no cmj, com este projeto por `/add-dir`.
- Autenticação: `Authorization: Token <token>`. URL: `{base}/api/{app}/{model}/{id}/{ação}/`, com barra
  final, menos em `/api/auth/token`.

## Versão e entrega

- Toda alteração é feita num branch próprio. O `git push` é sempre do responsável.
- A versão só muda quando o responsável decide gerar o instalador (`.deb` e `.msi`), e por enquanto
  avança a terceira casa (1.2.0, 1.2.1, 1.2.2...). Branch levado ao `main` não muda a versão. As regras
  estão em `docs/specs/infra/versionamento.md`.
- O CI (`.github/workflows/ci.yml`) roda `mvn -B verify` a cada push, em qualquer branch, sem
  precisar de PR; no `main`, cria a tag `v<versão>` se ela ainda não existe. Não gera nem publica
  instalador.
- Gerar não é publicar: o instalador só é publicado pelo responsável, depois da validação manual com
  certificado A1 e com token A3.

## Segurança

- PIN, senha de certificado, senha de login e token da API nunca vão para log, mensagem de erro, arquivo
  de teste ou commit. Em código novo, trafegam como `char[]` e são limpos depois do uso.
- Erro de PIN (`CKR_PIN_INCORRECT`, `CKR_PIN_LOCKED`, `CKR_PIN_EXPIRED`) interrompe na hora: nova
  tentativa automática pode bloquear o token.
- Teste nunca usa certificado, PIN ou senha reais, nem fala com servidor de verdade: o cliente HTTP é
  trocado por dublê.
- Risco de segurança encontrado é registrado na spec da capacidade, num branch que nunca vai ao
  repositório público, só ao interno (remoto `interno`), enviado pelo responsável, e avisado ao responsável
  (`docs/specs/README.md`, seção Publicação). Não o descreva em commit, PR, issue nem neste arquivo.

## Armadilhas

- **Duas resoluções**: o visualizador renderiza a 200 DPI e o PDF mede em pontos (72 DPI). Coordenada da
  tela vira coordenada do PDF por `AssinaturaService.SCALE_FACTOR_PDF`.
- **Origem do Y**: o `PDVisibleSignDesigner` desta versão do PDFBox posiciona o carimbo a partir do topo
  da página, e não da base.
- **Gravação incremental**: assinar sempre a partir dos bytes originais do arquivo
  (`saveIncremental`). Regravar o PDF inteiro invalida as assinaturas anteriores.
- **Testes no classpath**: o surefire roda com `useModulePath=false`. O aplicativo empacotado também roda
  do uber-JAR, no classpath.
- **`dist/` guarda os instaladores publicados**, fora do git. `mvn package` e `mvn verify` copiam o JAR
  para lá, e o perfil `deb` grava o `.deb` com o nome da versão: rodados no checkout, sobrescrevem o que
  houver com o mesmo nome. Build de conferência se faz numa cópia fora do repositório
  (`rsync -a --exclude target --exclude dist --exclude .git ./ <pasta temporária>/` e
  `mvn -B -f <pasta temporária>/pom.xml clean package -Pdeb`), apagada no fim.
- **Versão no `pom.xml`**: o `appVersion` dos perfis `deb` e `windows` tem de ser só números.
- **Perfis `deb` e `windows`** custaram a acertar e funcionam: mudança neles é mínima, e conferida pelo
  `effective-pom` de antes e de depois e pela lista de arquivos do `.deb`.
- **O instalador embute a runtime** do JDK que o gerou: a versão do Java entregue ao usuário é a da
  máquina de build.
- **`postinst` roda como root** na instalação do `.deb`.

## O que não fazer

- Não faça `git push` nem commit sem pedido.
- Não rode teste nem o aplicativo contra o portal de produção.
- Não leia nem commite `.pfx`, `.p12`, credenciais ou `.claude/settings.local.json`.
- Não commite `dist/` nem `target/`, e não rode `mvn package`, `mvn verify` nem os perfis `deb` e
  `windows` dentro do checkout sem pedido (veja Armadilhas).
- Não publique instalador nem crie release no GitHub.
- Não troque a versão do Java, do JavaFX ou de dependência fora do cartão que trata disso.

## Documentação

Compilar, testar e gerar os instaladores: `docs/guias/build.md`.

Forma do código novo ou refatorado: o contrato de implementação, `docs/arquitetura.md`. O que o programa
diz ao usuário: `docs/specs/ux/mensagens.md` (`UX-MSG`), a ler antes de mexer em mensagem de tela.

Specs em `docs/specs/<dominio>/<capacidade>.md`. Leia `docs/specs/README.md` (cabeçalho, marcadores, IDs,
fluxo, ligação com os testes, checagem, varredura de segurança, publicação) antes de criar ou alterar uma
spec. Skills: `spec-legado` para comportamento existente, `spec-nova` para funcionalidade nova,
`lote-assinalegis` para rodar vários cartões em sequência, um branch por cartão.

O plano, os cartões e os levantamentos ficam fora do repositório, em `~/.claude/plans/assinalegis/`
(`LEIA-ME.md` é o índice).
