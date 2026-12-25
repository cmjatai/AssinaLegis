# Arquitetura: contrato de implementação

> **Situação**: proposta, à espera do acordo do responsável.

Todo código novo ou refatorado segue este contrato. Ele diz em que pacote mora cada tipo de classe, quem pode
conhecer quem e quem monta tudo. O que o programa faz está nas specs (`docs/specs/`); aqui está só a forma.

Os pacotes ficam abaixo de `br.leg.go.jatai.assinalegis`, chamado aqui de **raiz**. Os pacotes `dominio`,
`aplicacao`, `infra` e `ui` e as classes que não existem ainda estão marcados como *a criar*: cada um nasce com a
primeira classe que precisar dele.

## Camadas

| Pacote | Faz | Não faz |
| --- | --- | --- |
| `dominio` (*a criar*) | Os dados e a integridade de cada objeto: records, enums e tipos `sealed` | Acessar rede, arquivo, tela ou biblioteca |
| `aplicacao` (*a criar*) | Os casos de uso: ordem dos passos, decisões por estado, validações, o que acontece em cada erro | Tocar em tela; ler rede, arquivo ou preferências por conta própria |
| `aplicacao.porta` (*a criar*) | As interfaces do que os casos de uso precisam do mundo de fora, com os tipos do `dominio` | Conter implementação ou decisão |
| `infra.<adaptador>` (*a criar*) | Implementar as portas com uma biblioteca e traduzir os dados e os erros dela | Decidir regra; conhecer outro adaptador |
| `ui` (*a criar*) | Ler a tela, chamar o caso de uso, mostrar o resultado | Decidir regra; chamar uma porta diretamente |
| raiz | Entrada (`Launcher`, `App`), montagem (`Montagem`, *a criar*) e o código legado | Ganhar qualquer outra classe |

`Launcher` e `App` ficam na raiz porque o `pom.xml` e os instaladores apontam para lá.

Os adaptadores são cinco: `infra.servidor` (OkHttp), `infra.certificado` (arquivo `.pfx` e token PKCS#11, com o
Bouncy Castle), `infra.pdf` (PDFBox e o desenho do carimbo), `infra.preferencias` (`java.util.prefs`) e
`infra.arquivos` (arquivos locais). Um sexto pede acordo.

## Quem pode conhecer quem

A linha conhece a coluna. O que não tem "sim" é proibido.

| | `dominio` | `aplicacao` | `aplicacao.porta` | `infra` | `ui` | raiz |
| --- | --- | --- | --- | --- | --- | --- |
| `dominio` | sim | | | | | |
| `aplicacao` | sim | sim | sim | | | |
| `aplicacao.porta` | sim | | sim | | | |
| `infra.<adaptador>` | sim | | sim | só o próprio | | só os serviços legados |
| `ui` | sim | sim | | | sim | |
| `Montagem` | sim | sim | sim | sim | sim | sim |
| demais classes da raiz | sim | sim | | | sim | sim, e `Montagem` só pelo `App` |

A `ui` não conhece as portas para que todo ponto de entrada passe pelo caso de uso, e a regra valha em todos.

## O que atravessa uma porta

Só tipos do `dominio`, outras portas e tipos básicos do JDK. Nenhum tipo de biblioteca atravessa: nem
`PDDocument`, nem `JsonNode`, nem os do OkHttp e do Bouncy Castle, nem componente JavaFX. Os casos difíceis:

- **Página desenhada**: `java.awt.image.BufferedImage`. É do JDK, o PDFBox já a produz, e o teste a confere sem
  tela. A `ui` a converte em imagem do JavaFX. Quem a recebe não a altera.
- **PDF aberto**: a porta devolve outra porta, `DocumentoAberto`, que é `AutoCloseable` e responde quantas páginas
  há e desenha uma delas. O `PDDocument` fica dentro do adaptador.
- **Certificado**: `KeyStore` e chave privada ficam dentro de `infra.certificado`. A porta entrega **quem
  assina**, e não a chave: um `Assinante`, `AutoCloseable`, que diz os dados do certificado e transforma o conteúdo
  a assinar no bloco CMS. O adaptador do PDF chama o `Assinante` sem saber se ele é A1 ou A3.
- **Resposta do servidor**: o adaptador lê o JSON e devolve records do `dominio`. O nome de campo da API não sai de
  `infra.servidor`.

## Montagem

`Montagem` é a raiz de composição: uma classe só, criada pelo `App`, sem framework de injeção. É o único lugar que
escolhe adaptadores e os entrega aos casos de uso, e os casos de uso aos controllers.

- Toda classe recebe as colaboradoras pelo construtor. Ninguém recebe a própria `Montagem` nem pede colaboradora
  a ela.
- Os controllers também: a `Montagem` guarda, para cada classe de controller, como criá-la, e entrega isso ao
  `FXMLLoader` por `setControllerFactory`. A mesma fábrica atende os controllers de `fx:include`. Classe de
  controller desconhecida é erro na abertura da tela.
- Todo FXML é aberto por `ui.CarregadorDeTela` (*a criar*), que já leva a fábrica. Tela que abre outra tela recebe
  o carregador pelo construtor.
- O que só o `App` tem, como abrir um endereço no navegador, chega aos controllers do mesmo modo.

O FXML mora em `src/main/resources`, na pasta do mesmo pacote do seu controller. Pacote com controller precisa de
`opens ... to javafx.fxml` no `module-info.java`, acrescentado junto com a primeira classe do pacote. Os testes e o
programa empacotado rodam no classpath e não acusam a falta; o `mvn javafx:run` e a regra R14 acusam.

## O padrão de cada tipo de classe

| Tipo de classe | Padrão | Forma |
| --- | --- | --- |
| Caso de uso | Command, com o pedido em separado | Classe em `aplicacao`, verbo no infinitivo (`AssinarDocumentos`), um método público principal |
| Dado e valor | Value Object | `record` em `dominio`, que se valida no construtor |
| Estado do documento na lista | Tipo fechado | `sealed` (se cada estado tem os seus dados) ou `enum`, nunca combinação de campos |
| Servidor, token, PDF, preferências, arquivos | Ports and Adapters | Interface em `aplicacao.porta`, implementação em `infra.<adaptador>` |
| Origem do certificado (A1, A3) | Strategy | Uma porta, uma implementação por origem; o caso de uso escolhe pelo pedido |
| Mudança de configuração | Observer | A porta aceita um `Consumer` com a configuração nova; a `ui` se inscreve por um caso de uso |
| Tela | MVC, com o controller fino | FXML e controller em `ui`; o controller não guarda regra |
| Criação dos objetos | Composition Root e Factory | `Montagem` e a fábrica de controllers |

Singleton e método estático de serviço não entram em código novo.

## Convivência com o legado

O código legado está todo na raiz e se move aos poucos.

- **Comportamento novo ou corrigido nasce em classe do contrato**, chamada pelo controller legado, que a recebe
  pelo construtor. O resto da classe legada fica como está até a refatoração dela.
- **A raiz é fechada**: a única classe nova que recebe é a `Montagem`. Classe legada que se esvazia é apagada.
- **O legado pode conhecer o contrato, e o contrato não conhece o legado.** A exceção é o adaptador, que pode
  embrulhar um dos quatro serviços legados: `ConfigService`, `ApiService`, `TokenService` e `AssinaturaService`.
  Ele o recebe pelo construtor, e no código novo só a `Montagem` chama `getInstance()`.
- Controller legado que ganha colaboradora passa a ser criado pela `Montagem`, e a tela dele, a ser aberta pelo
  `CarregadorDeTela`.

## Exemplo: assinar uma lista de documentos

Os nomes ilustram a forma; os definitivos são os da spec da capacidade.

| Passo | Classe | Camada | Padrão |
| --- | --- | --- | --- |
| 1. Lê a seleção, a posição do carimbo e a senha, e faz o pedido | `DocumentosController` | `ui` | Controller |
| 2. Leva os dados do pedido | `PedidoDeAssinatura`, com `EscolhaDeCertificado` (`sealed`: A1 ou A3) | `dominio` | Value Object |
| 3. Confere o pedido e conduz a lista, documento a documento | `AssinarDocumentos` | `aplicacao` | Command |
| 4. Abre o certificado escolhido e entrega o `Assinante` | `OrigemDoCertificado` | `aplicacao.porta` | Strategy |
| | `ArquivoPfx`, `TokenPkcs11` | `infra.certificado` | Adapter |
| 5. Põe o carimbo e a assinatura no PDF, chamando o `Assinante` | `AssinadorDePdf` | `aplicacao.porta` | Porta |
| | `AssinadorPdfBox` | `infra.pdf` | Adapter |
| 6. Diz como ficou cada documento | `EstadoDoDocumento` (`sealed`) | `dominio` | Tipo fechado |
| 7. Fecha o `Assinante` e devolve o resultado da lista | `AssinarDocumentos` | `aplicacao` | Command |
| 8. Mostra o resultado | `DocumentosController` | `ui` | Controller |

Quem liga as peças é a `Montagem`. O teste de `AssinarDocumentos` usa dublês de `OrigemDoCertificado` e
`AssinadorDePdf`, sem tela, token nem PDF.

## Conferido por código

Valem para as classes de `src/main/java`. Classe interna conta como a classe de topo dela; "conhecer" é aparecer
como dependência no `jdeps`. Regra de pacote que ainda não existe passa vazia.

| Regra | O que o teste confere |
| --- | --- |
| R1 | Toda classe está na raiz, em `dominio`, `aplicacao`, `aplicacao.porta`, `ui` ou `infra.<adaptador>`, com adaptador `servidor`, `certificado`, `pdf`, `preferencias` ou `arquivos` |
| R2 | As classes da raiz estão nesta lista: `Launcher`, `App`, `Montagem`, `MainController`, `DocumentViewerController`, `ConfigController`, `ConfigService`, `ApiService`, `TokenService`, `AssinaturaService` |
| R3 | Do projeto, `dominio` só conhece `dominio` |
| R4 | Do projeto, `aplicacao` só conhece `aplicacao`, `aplicacao.porta` e `dominio`; e `aplicacao.porta` só conhece `aplicacao.porta` e `dominio` |
| R5 | Todo tipo de topo de `aplicacao.porta` é interface |
| R6 | Do projeto, `ui` só conhece `ui`, `aplicacao` e `dominio` |
| R7 | Do projeto, cada `infra.<adaptador>` só conhece a si mesmo, `aplicacao.porta`, `dominio` e, da raiz, `ConfigService`, `ApiService`, `TokenService` e `AssinaturaService` |
| R8 | Na raiz, só `Montagem` conhece `infra` e `aplicacao.porta`, e só `App` conhece `Montagem` |
| R9 | De fora do projeto, `dominio` e `aplicacao` (com `aplicacao.porta`) só conhecem os pacotes `java.lang` (e subpacotes), `java.util`, `java.util.function`, `java.util.stream`, `java.util.regex`, `java.util.concurrent`, `java.time` (e subpacotes), `java.math` e `java.text`, e as classes `java.io.InputStream`, `java.nio.file.Path`, `java.net.URI` e `java.awt.image.BufferedImage` |
| R10 | Fora da raiz, só `ui` conhece `javafx` |
| R11 | Fora da raiz, só conhecem a biblioteca: `okhttp3`, `okio` e `java.net.http`, `infra.servidor`; `org.apache`, `infra.pdf`; `org.bouncycastle`, `java.security.KeyStore`, `java.security.PrivateKey` e `java.security.Provider`, `infra.certificado`; `java.util.prefs`, `infra.preferencias`; `com.fasterxml.jackson`, qualquer `infra` |
| R12 | Em `ui`, só `CarregadorDeTela` conhece `javafx.fxml.FXMLLoader` |
| R13 | Todo `fx:controller` aponta para uma classe que existe, na raiz ou em `ui`, e o FXML está na pasta do pacote dela |
| R14 | Todo pacote com classe de `fx:controller` está em `opens ... to javafx.fxml` no `module-info`, e o módulo só exporta a raiz |
| R15 | Em `dominio`, `aplicacao`, `infra` e `ui`, todo campo `static` é `final`; fora de `dominio` e de enum, nenhum é do tipo da própria classe |
| R16 | Em `aplicacao`, `infra` e `ui`, só método `private` é `static`, salvo `values` e `valueOf` de enum |
