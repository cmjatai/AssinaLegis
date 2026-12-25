package br.leg.go.jatai.assinalegis.specs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Verificação do índice")
class VerificacaoDeIndiceTest {

    @TempDir
    Path raiz;

    @Test
    @DisplayName("Spec com linha no índice não tem achado")
    void casoLimpo() throws IOException {
        assertEquals(List.of(), new RepositorioDeAmostra(raiz).comSpec("").achados(new VerificacaoDeIndice()));
    }

    @Test
    @DisplayName("SPEC-IND: spec sem linha no índice")
    void specForaDoIndice() throws IOException {
        assertEquals(List.of("SPEC-IND 1"), new RepositorioDeAmostra(raiz)
                .com(RepositorioDeAmostra.SPEC.toString(), RepositorioDeAmostra.cabecalho())
                .achados(new VerificacaoDeIndice()));
    }

    @Test
    @DisplayName("SPEC-IND: linha do índice sem spec")
    void linhaSemSpec() throws IOException {
        assertEquals(List.of("SPEC-IND 7"), new RepositorioDeAmostra(raiz)
                .comLinhaNoIndice("amostra/sumiu.md").achados(new VerificacaoDeIndice()));
    }
}
