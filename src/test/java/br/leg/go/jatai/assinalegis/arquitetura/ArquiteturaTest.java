package br.leg.go.jatai.assinalegis.arquitetura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.spi.ToolProvider;
import java.util.stream.Collectors;

import static br.leg.go.jatai.assinalegis.arquitetura.MedidaDoLegado.CATCH_EXCEPTION;
import static br.leg.go.jatai.assinalegis.arquitetura.MedidaDoLegado.CONSOLE;
import static br.leg.go.jatai.assinalegis.arquitetura.MedidaDoLegado.GET_INSTANCE;
import static br.leg.go.jatai.assinalegis.arquitetura.MedidaDoLegado.PRINT_STACK_TRACE;
import static br.leg.go.jatai.assinalegis.arquitetura.MedidaDoLegado.RUN_LATER;
import static br.leg.go.jatai.assinalegis.arquitetura.MedidaDoLegado.THREAD;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * As regras da tabela "Conferido por código" de {@code docs/arquitetura.md} sobre o projeto, com uma
 * violação por linha: {@code regra classe -> dependência: motivo}. Roda na raiz do projeto.
 */
@DisplayName("Contrato de implementação")
class ArquiteturaTest {

    /** Os tetos da R26. Só diminuem. */
    private static final Map<String, Map<MedidaDoLegado, Integer>> TETOS = Map.of(
            "ApiService", Map.of(GET_INSTANCE, 2),
            "App", Map.of(RUN_LATER, 1, GET_INSTANCE, 2, CONSOLE, 1),
            "AssinaturaService", Map.of(GET_INSTANCE, 4, PRINT_STACK_TRACE, 4, CONSOLE, 1, CATCH_EXCEPTION, 5),
            "ConfigController", Map.of(GET_INSTANCE, 1),
            "ConfigService", Map.of(THREAD, 1, GET_INSTANCE, 2, PRINT_STACK_TRACE, 2, CATCH_EXCEPTION, 2),
            "DocumentViewerController", Map.of(THREAD, 13, RUN_LATER, 22, GET_INSTANCE, 4,
                    PRINT_STACK_TRACE, 8, CATCH_EXCEPTION, 11),
            "MainController", Map.of(THREAD, 1, RUN_LATER, 4, GET_INSTANCE, 2, PRINT_STACK_TRACE, 2,
                    CATCH_EXCEPTION, 2),
            "TokenService", Map.of(CONSOLE, 1, CATCH_EXCEPTION, 1));

    @Test
    @DisplayName("O código do projeto cumpre as regras R1 a R26")
    void projetoSemViolacoes() throws IOException {
        var leitor = new LeitorDoProjeto(new LeitorDeDependencias(ToolProvider.findFirst("jdeps").orElseThrow()),
                getClass().getClassLoader());
        Projeto projeto = leitor.ler(Path.of("target/classes"), Path.of("src/main/java"),
                Path.of("src/main/resources"));
        // Sem entrada, toda regra passaria.
        assertFalse(projeto.tipos().isEmpty(), "nenhuma classe lida");
        assertFalse(projeto.dependencias().isEmpty(), "nenhuma dependência lida");
        assertFalse(projeto.fontes().isEmpty(), "nenhum fonte lido");
        assertFalse(projeto.telas().isEmpty(), "nenhum fx:controller lido");

        List<Verificacao> regras = List.of(
                new VerificacaoR01Pacotes(), new VerificacaoR02RaizFechada(), new VerificacaoR03Dominio(),
                new VerificacaoR04Aplicacao(), new VerificacaoR05Portas(), new VerificacaoR06Ui(),
                new VerificacaoR07Adaptador(), new VerificacaoR08Raiz(), new VerificacaoR09Jdk(),
                new VerificacaoR10Javafx(), new VerificacaoR11Bibliotecas(), new VerificacaoR12Fxml(),
                new VerificacaoR13Controladores(), new VerificacaoR14Modulo(),
                new VerificacaoR15CamposEstaticos(), new VerificacaoR16MetodosEstaticos(),
                new VerificacaoR17Threads(), new VerificacaoR18Execucao(), new VerificacaoR19FaltaDeMemoria(),
                new VerificacaoR20Falha(), new VerificacaoR21Segredo(), new VerificacaoR22CampoDeSegredo(),
                new VerificacaoR23Log(), new VerificacaoR24Capturas(), new VerificacaoR25Mensagens(),
                new VerificacaoR26TetoDoLegado(TETOS));

        List<Violacao> violacoes = regras.stream().flatMap(r -> r.verificar(projeto).stream()).toList();

        if (!violacoes.isEmpty()) {
            fail(violacoes.size() + " violação(ões) de docs/arquitetura.md:\n"
                    + violacoes.stream().map(Violacao::toString).collect(Collectors.joining("\n")));
        }
    }
}
