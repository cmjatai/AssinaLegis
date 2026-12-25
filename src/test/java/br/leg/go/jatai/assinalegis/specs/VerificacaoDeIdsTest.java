package br.leg.go.jatai.assinalegis.specs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Verificação de IDs")
class VerificacaoDeIdsTest {

    /** A primeira linha depois do cabeçalho da amostra. */
    private static final int INICIO = 9;

    @TempDir
    Path raiz;

    private RepositorioDeAmostra repositorio;

    @BeforeEach
    void preparar() throws IOException {
        repositorio = new RepositorioDeAmostra(raiz);
    }

    private List<String> achados(String corpo) throws IOException {
        return repositorio.comSpec(corpo).achados(new VerificacaoDeIds());
    }

    @Test
    @DisplayName("Spec bem escrita não tem achado")
    void casoLimpo() throws IOException {
        assertEquals(List.of(), achados("""
                ## Regras
                - AMO-STR-001 [acordado] Regra.
                - AMO-STR-002 [retirada] Substituída por AMO-STR-001.
                ## Riscos de segurança
                - AMO-STR-SEG-001 [Baixa] [observado] Risco.
                """));
    }

    @Test
    @DisplayName("SPEC-DUP: ID definido duas vezes")
    void idRepetido() throws IOException {
        assertEquals(List.of("SPEC-DUP " + (INICIO + 1)), achados("""
                - AMO-STR-001 [acordado] Regra.
                - AMO-STR-001 [acordado] Outra.
                """));
    }

    @Test
    @DisplayName("SPEC-FMT: ID fora do formato, com ênfase, ou sem três algarismos")
    void idForaDoFormato() throws IOException {
        assertEquals(List.of("SPEC-FMT 9", "SPEC-FMT 10", "SPEC-FMT 11"), achados("""
                - AMO-STR-1 [acordado] Regra.
                - amo-str-002 [acordado] Regra.
                - **AMO-STR-003** [acordado] Regra.
                """));
    }

    @Test
    @DisplayName("SPEC-FMT: marcador ausente, inválido, repetido ou de outro tipo de entrada")
    void marcadorInvalido() throws IOException {
        assertEquals(List.of("SPEC-FMT 10", "SPEC-FMT 11", "SPEC-FMT 12", "SPEC-FMT 13", "SPEC-FMT 14"), achados("""
                ## Regras
                - AMO-STR-001 Regra sem marcador.
                - AMO-STR-002 [aprovado] Regra.
                - AMO-STR-003 [acordado] [observado] Regra.
                - AMO-STR-004 [confirmado] Marcador de risco.
                - AMO-STR-005 [acordado] [fluxo] Marca a mais.
                """));
    }

    @Test
    @DisplayName("SPEC-FMT: risco sem severidade ou com marcador de regra")
    void riscoForaDoFormato() throws IOException {
        assertEquals(List.of("SPEC-FMT 9", "SPEC-FMT 10"), achados("""
                - AMO-STR-SEG-001 [observado] Risco.
                - AMO-STR-SEG-002 [Alta] [acordado] Risco.
                """));
    }

    @Test
    @DisplayName("SPEC-PREFIXO: dois prefixos na mesma spec")
    void doisPrefixosNaSpec() throws IOException {
        assertEquals(List.of("SPEC-PREFIXO 10"), achados("""
                - AMO-STR-001 [acordado] Regra.
                - AMO-OUT-001 [acordado] Regra.
                - AMO-OUT-002 [acordado] Regra.
                """));
    }

    @Test
    @DisplayName("SPEC-PREFIXO: o mesmo prefixo em duas specs")
    void prefixoEmDuasSpecs() throws IOException {
        repositorio.comSpec("amostra/z.md", RepositorioDeAmostra.cabecalho() + "- AMO-STR-002 [acordado] Regra.\n");

        assertEquals(List.of("SPEC-PREFIXO 9"), achados("- AMO-STR-001 [acordado] Regra.\n"));
    }

    @Test
    @DisplayName("SPEC-PREFIXO: o prefixo reservado para exemplos")
    void prefixoReservado() throws IOException {
        assertEquals(List.of("SPEC-PREFIXO 9"), achados("- PREFIXO-001 [acordado] Regra.\n"));
    }
}
