# Arquitetura: contrato de implementação

> **Situação**: acordado com o responsável em 2026-12-25. Mudança neste contrato pede novo acordo.

Todo código novo ou refatorado segue este contrato. Ele diz em que pacote mora cada tipo de classe, quem pode
conhecer quem, quem monta tudo e como o erro, a espera, o segredo e o log atravessam as camadas. O que o programa faz
está nas specs (`docs/specs/`); aqui está só a forma.

Os pacotes ficam abaixo de `br.leg.go.jatai.assinalegis`, chamado aqui de **raiz**. Os pacotes `dominio`,
`aplicacao`, `infra` e `ui` ainda não existem, nem as classes deles citadas aqui: são todos *a criar*, cada um com a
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
`infra.arquivos` (arquivos locais e o log). Adaptador novo, ou subpacote novo em outra camada, pede acordo.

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

Singleton e método estático de serviço não entram em código novo. Os nomes são em português, com o sufixo do padrão
quando ajudar (`DocumentosController`).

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

## Erro

O adaptador traduz o erro da biblioteca numa `Falha`, tipo fechado do `dominio` com os dados de que o caso de uso e a
mensagem precisam, e a lança dentro de `OperacaoFalhou`, exceção verificada que guarda a causa para o log.

```java
public sealed interface Falha {
    boolean paraOLote();

    record PinBloqueado() implements Falha { public boolean paraOLote() { return true; } }
    record PdfIlegivel(String documento) implements Falha { public boolean paraOLote() { return false; } }
}
```

- **Um item ou uma operação só**: exceção. **Lote**: resultado. `ResultadoDoLote` traz todos os itens do pedido, cada
  um com a sua `Situacao` (`Feito`, `Falhou` com a `Falha`, ou `NaoTentado`), e os avisos, que são falhas que não
  impediram o trabalho.
  O que falha antes do primeiro item, como abrir o certificado, é exceção: nada foi feito, e a `ui` pode pedir de novo.
- **Parar ou seguir o lote** é propriedade da `Falha`, lida pelo caso de uso; a tela não decide. Falha de PIN, chave ou
  token, credencial errada, sessão vencida, falta de conexão e pedidos demais ao servidor (429) param. A de um
  documento, inclusive a demora, a recusa ou o defeito do servidor (5xx) só nele, não para. Cada falha tem uma resposta
  só, a mesma em todo o programa.
- **Nomes fixados**, porque atravessam telas: param `SemConexao`, `PedidosDemais`, `SessaoVencida`,
  `CredencialIncorreta` (servidor), `SenhaDoCertificadoIncorreta` (A1), `PinIncorreto`, `PinBloqueado` e `PinVencido`;
  não param `ServidorDemorou`, `ServidorRecusou`, `PdfIlegivel`, `FaltaDeMemoria` e `Inesperada`. Os de chave e de token
  são da spec do certificado, e o texto de cada uma está em `docs/specs/ux/mensagens.md`.
- **Falha de PIN nunca é tentada de novo pelo programa**, nem com outro driver. Só o usuário recomeça.
- **`aplicacao.Tentativa`** envolve cada item do lote e cada operação só. É o único lugar que captura
  `OutOfMemoryError`, que vira `FaltaDeMemoria`, e `RuntimeException`, que vira `Inesperada`. Nenhuma das duas para o
  lote.
- **O texto** é escolhido por `ui.TextoDaFalha`, com `switch` sobre a `Falha`, sem `default`: falha nova sem texto não
  compila. Cancelar não é falha.

```java
try {
    situacao = new Situacao.Feito<>(tentativa.de(() -> assinador.assinar(documento, assinante)));
} catch (OperacaoFalhou e) {
    LOG.log(Level.WARNING, "Não assinado: " + documento.nome(), e);
    situacao = new Situacao.Falhou<>(e.falha());
    parar = e.falha().paraOLote();
}
```

## Trabalho em segundo plano

O caso de uso é síncrono e não sabe de thread. Fala com quem o chamou por duas interfaces de `aplicacao`, que a `ui`
implementa: `Andamento`, para dizer em que item está e saber, entre um item e outro, se pediram para parar; e
`Perguntas`, para o que depende do usuário no meio do trabalho, como escolher e confirmar o certificado já aberto. A
pergunta espera a resposta, e janela fechada é "não". Assim o PIN é enviado uma vez só.

`ui.Execucao` é a única que passa da thread da interface para outra e volta. Os executores nascem na `Montagem`, que os
encerra quando o `App` para. O controller diz o que rodar e o que mostrar:

```java
execucao.trabalhar(
        andamento -> assinarDocumentos.executar(pedido, perguntas, andamento),
        resultado -> mostrarResultado(resultado),
        falha -> mostrarErro(textoDaFalha.de(falha)));
```

| Tipo | Exemplos | Quantos por vez | Botões e progresso | Resposta atrasada |
| --- | --- | --- | --- | --- |
| Trabalho que altera | entrar, assinar, enviar, salvar | um; outro é recusado | sim | sempre entregue |
| Trabalho que só lê | buscar a lista, carregar arquivos locais | um; o novo toma o lugar do anterior | sim | descartada |
| Leitura | baixar o PDF, desenhar a página | os da fila dela | não | descartada |

- **Trabalho em curso** é uma propriedade só, da `Execucao`. Os botões, o progresso e a saída do programa a consultam.
- **Parar** é um pedido, atendido depois do item atual, e o resultado chega com o que foi feito. Trabalho que altera
  não se interrompe por `Task.cancel()`, que perde o resultado.
- **Resposta atrasada**: cada lugar da tela (a lista, a página) tem uma `ui.Vez`, um número que avança quando o conteúdo
  muda. A `Execucao` compara na entrega o número do pedido com o atual e descarta o antigo. Controller não compara.
- **Gravar o que veio de fora**: o caso de uso grava dizendo a origem (a URL), e a porta recusa se ela já mudou. A
  comparação e a gravação são uma operação só.
- **Estado que dura entre casos de uso** (a conta aberta, o segredo guardado) mora numa classe de `aplicacao`, com
  métodos `synchronized`. Os dados do `dominio` não mudam, e o `byte[]` de um PDF não se altera depois de entregue.
- O estado da lista na tela só muda na thread da interface, com o que a `Execucao` entrega.

## Segredo

PIN, senha e token da API são `dominio.Segredo`: guarda `char[]`, limpa-se ao fechar e não se mostra em `toString`.

```java
try (var segredo = pedido.segredo();
     var assinante = tentativa.de(() -> origem.abrir(segredo))) {
    // confirma e percorre o lote
}
```

| Passagem | Quem fecha |
| --- | --- |
| Do campo da tela ao pedido: `ui.CampoDeSegredo` cria o `Segredo` a partir dos caracteres e esvazia o campo | A `ui`, se desistir antes de chamar o caso de uso |
| Da `ui` ao caso de uso | O caso de uso, com êxito ou com falha |
| Do caso de uso ao adaptador | O caso de uso: o adaptador só o usa durante a chamada, sem guardar nem limpar |
| Do servidor ao programa (token da API): o adaptador cria o `Segredo` ao ler a resposta | Quem o recebe |
| Segredo guardado durante a sessão, onde a spec permite | A classe de `aplicacao` que o guarda. Ela entrega cópias, e quem pede a cópia a fecha |

- O PIN do token nunca é guardado. O prazo do segredo guardado é conferido com um `Clock` recebido pelo construtor, e
  um agendador da `Montagem` avisa a hora de esquecer.
- **Biblioteca que só aceita `String`** (o cabeçalho HTTP): o adaptador a cria na última linha possível, em variável
  local, e não a guarda em campo. `String` não se limpa: isso reduz a exposição, não a elimina.

## Recurso

Quem abre fecha, por `try-with-resources`: resposta HTTP, `DocumentoAberto`, `Assinante`. O `Assinante` dura o lote, e
com ele a sessão do token: abre uma vez, antes do primeiro item, e fecha depois do último, com êxito ou com falha.

Recurso que dura mais que um método, como o PDF em exibição, tem um dono só: uma classe de `aplicacao` que é
`AutoCloseable`. Um `DocumentoAberto` é usado por uma thread de cada vez, e quem assina abre o seu, a partir dos bytes.

## Log

`System.Logger`, um por classe. Registra quem captura e não relança: o caso de uso, na falha de um item; a `Execucao`,
no resto. Um erro, um registro.

- **Nunca entram**: segredo, conteúdo de documento, cabeçalho de autenticação, corpo do pedido e da resposta de login.
  De outra resposta de erro do servidor, só um trecho curto.
- **A causa também conta**: exceção cujo texto possa trazer um desses, como a do leitor de JSON, não é encadeada. O
  adaptador guarda no lugar dela o nome do tipo do erro.
- **O rastro da exceção só vai ao arquivo**. A tela mostra o texto da `Falha`, nunca o `getMessage()`.
- `infra.arquivos` grava o arquivo de log, com o `java.util.logging`, e a `Montagem` o liga antes de criar o resto. Das
  bibliotecas, só entra de aviso para cima. A primeira classe que o usar acrescenta `requires java.logging` ao
  `module-info.java`.

## Testes

| Onde está a regra | Como se testa |
| --- | --- |
| `dominio`, `aplicacao` | JUnit, sem JavaFX, com dublê das portas, de `Andamento` e de `Perguntas` escrito à mão. Nenhuma biblioteca de dublês entra |
| `infra.servidor` | Servidor de mentira em `127.0.0.1`, sobre `java.net.ServerSocket`. O `HttpServer` do JDK não compila nos testes sem mudar o `pom.xml` |
| `infra.certificado`, `infra.pdf` | Certificado e PDF gerados na hora. O token A3 real é validação manual |
| `ui` | Só o que é da tela, com TestFX: botão desativado, texto no lugar certo, resposta atrasada descartada |

```java
@Test
void falhaDePinParaOLote() throws Exception {
    AssinadorDePdf bloqueado = (documento, assinante) -> { throw new OperacaoFalhou(new Falha.PinBloqueado(), null); };
    var resultado = assinarCom(bloqueado, "a.pdf", "b.pdf");
    assertInstanceOf(Situacao.Falhou.class, resultado.itens().get(0).situacao());
    assertInstanceOf(Situacao.NaoTentado.class, resultado.itens().get(1).situacao());
}
```

Todo caso de uso em lote tem teste de: falha que para, falha que não para, parada pedida e segredo fechado no fim.

## Exemplo: assinar uma lista de documentos

Os nomes ilustram a forma; os definitivos são os da spec da capacidade.

| Passo | Classe | Camada | Padrão |
| --- | --- | --- | --- |
| 1. Lê a seleção, a posição do carimbo e a senha, e faz o pedido | `DocumentosController` | `ui` | Controller |
| 2. Leva os dados do pedido | `PedidoDeAssinatura`, com `EscolhaDeCertificado` (`sealed`: A1 ou A3) | `dominio` | Value Object |
| 3. Confere o pedido, pergunta o que falta e conduz a lista, documento a documento | `AssinarDocumentos` | `aplicacao` | Command |
| 4. Abre o certificado escolhido e entrega o `Assinante` | `OrigemDoCertificado` | `aplicacao.porta` | Strategy |
| | `ArquivoPfx`, `TokenPkcs11` | `infra.certificado` | Adapter |
| 5. Põe o carimbo e a assinatura no PDF, chamando o `Assinante` | `AssinadorDePdf` | `aplicacao.porta` | Porta |
| | `AssinadorPdfBox` | `infra.pdf` | Adapter |
| 6. Diz como ficou cada documento | `EstadoDoDocumento` (`sealed`) | `dominio` | Tipo fechado |
| 7. Fecha o `Assinante` e o segredo e devolve `ResultadoDoLote` | `AssinarDocumentos` | `aplicacao` | Command |
| 8. Mostra o resultado | `DocumentosController` | `ui` | Controller |

Quem liga as peças é a `Montagem`. O teste de `AssinarDocumentos` usa dublês de `OrigemDoCertificado` e
`AssinadorDePdf`, sem tela, token nem PDF.

## Conferido por código

O teste roda no `mvn test`, e violação o quebra. As regras valem para as classes de `src/main/java`. Classe interna
conta como a classe de topo dela; "conhecer" é aparecer como dependência no `jdeps`. Classes legadas são as da R2,
menos `Montagem`. Regra de pacote ou de classe que ainda não existe passa vazia.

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
| R9 | De fora do projeto, `dominio` e `aplicacao` (com `aplicacao.porta`) só conhecem os pacotes `java.lang` (e subpacotes), `java.util`, `java.util.function`, `java.util.stream`, `java.util.regex`, `java.time` (e subpacotes), `java.math` e `java.text`, e as classes `java.io.InputStream`, `java.nio.file.Path`, `java.net.URI` e `java.awt.image.BufferedImage` |
| R10 | Fora da raiz, só `ui` conhece `javafx` |
| R11 | Fora da raiz, só conhecem a biblioteca: `okhttp3`, `okio` e `java.net.http`, `infra.servidor`; `org.apache`, `infra.pdf`; `org.bouncycastle`, `java.security.KeyStore`, `java.security.PrivateKey` e `java.security.Provider`, `infra.certificado`; `java.util.prefs`, `infra.preferencias`; `com.fasterxml.jackson`, qualquer `infra` |
| R12 | Em `ui`, só `CarregadorDeTela` conhece `javafx.fxml.FXMLLoader` |
| R13 | Todo `fx:controller` aponta para uma classe que existe, na raiz ou em `ui`, e o FXML está na pasta do pacote dela |
| R14 | Todo pacote com classe de `fx:controller` está em `opens ... to javafx.fxml` no `module-info`, e o módulo só exporta a raiz |
| R15 | Em `dominio`, `aplicacao`, `infra` e `ui`, todo campo `static` é `final`; fora de `dominio` e de enum, nenhum é do tipo da própria classe |
| R16 | Em `aplicacao`, `infra` e `ui`, só método `private` é `static`, salvo `values` e `valueOf` de enum |
| R17 | Fora das classes legadas, só `Montagem` conhece `java.lang.Thread` e, de `java.util.concurrent`, as classes `Executors`, `ThreadPoolExecutor`, `ScheduledThreadPoolExecutor` e `ForkJoinPool` |
| R18 | Em `ui`, só `Execucao` conhece `javafx.concurrent` e `javafx.application.Platform` |
| R19 | Só `aplicacao.Tentativa` conhece `java.lang.OutOfMemoryError` |
| R20 | `dominio.Falha` é interface `sealed`, e o fonte de `ui.TextoDaFalha` não contém a palavra `default` |
| R21 | `dominio.Segredo` implementa `AutoCloseable`, não é `record`, declara `toString`, e nenhum outro método público dele devolve `String` |
| R22 | Fora das classes legadas, só `ui.CampoDeSegredo` conhece `javafx.scene.control.PasswordField`, e o fonte dele não contém `getText(` |
| R23 | Só `infra.arquivos` e `Montagem` conhecem `java.util.logging` |
| R24 | Fora das classes legadas, nenhum fonte contém `printStackTrace(`, `System.out`, `System.err`, `catch (Exception` ou `catch (Throwable`; `catch (RuntimeException`, só o de `Tentativa` |
| R25 | Em `ui`, nenhum fonte contém `getMessage(` nem `getLocalizedMessage(` |
| R26 | Em cada classe legada, o número de linhas com `new Thread(`, `Platform.runLater(`, `getInstance()`, `printStackTrace(`, `System.out` ou `System.err`, e `catch (Exception` é igual ao teto guardado no teste, que só diminui |
