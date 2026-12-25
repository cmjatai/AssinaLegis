package br.leg.go.jatai.assinalegis.specs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Verificação do cabeçalho")
class VerificacaoDeCabecalhoTest {

    @TempDir
    Path raiz;

    private List<String> achados(String conteudo) throws IOException {
        return new RepositorioDeAmostra(raiz).comSpec("amostra/spec.md", conteudo)
                .achados(new VerificacaoDeCabecalho());
    }

    @Test
    @DisplayName("Cabeçalho completo não tem achado")
    void casoLimpo() throws IOException {
        assertEquals(List.of(), achados(RepositorioDeAmostra.cabecalho()));
    }

    @Test
    @DisplayName("\"a criar\" e \"nenhum\" dispensam o caminho")
    void semCaminho() throws IOException {
        assertEquals(List.of(), achados(RepositorioDeAmostra.cabecalho()
                .replace("`pom.xml`", "`src/Novo.java` a criar").replace("`src/test/java/`", "nenhum")));
    }

    @Test
    @DisplayName("SPEC-CAB: falta um campo")
    void faltaCampo() throws IOException {
        assertEquals(List.of("SPEC-CAB 1"),
                achados(RepositorioDeAmostra.cabecalho().replace("Status: acordado\n", "")));
    }

    @Test
    @DisplayName("SPEC-CAB: Quando ler vazio")
    void quandoLerVazio() throws IOException {
        assertEquals(List.of("SPEC-CAB 7"),
                achados(RepositorioDeAmostra.cabecalho().replace(" Antes de testar a checagem.", "")));
    }

    @Test
    @DisplayName("SPEC-CAB: caminho que não existe, no código e nos testes")
    void caminhoInexistente() throws IOException {
        assertEquals(List.of("SPEC-CAB 5", "SPEC-CAB 6"), achados(RepositorioDeAmostra.cabecalho()
                .replace("`pom.xml`", "`pom.xml`, `sumiu.xml`").replace("src/test/java/", "src/test/Sumiu.java")));
    }
}
