package br.leg.go.jatai.assinalegis.specs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Verificação da ligação com os testes")
class VerificacaoDeTestesTest {

    private static final Path ARQUIVO = Path.of("src/test/java/x/AmostraTest.java");

    @TempDir
    Path raiz;

    private MarcaDeTeste marca(String id) {
        return new MarcaDeTeste(IdDeRegra.de(id).orElseThrow(), "x.AmostraTest", ARQUIVO);
    }

    private List<String> achados(String corpo, MarcaDeTeste... marcas) throws IOException {
        return new RepositorioDeAmostra(raiz).comSpec(corpo).achados(new VerificacaoDeTestes(List.of(marcas)));
    }

    @Test
    @DisplayName("Regra implementada ou observada com teste declarado não tem achado")
    void casoLimpo() throws IOException {
        assertEquals(List.of(), achados("""
                - AMO-STR-001 [implementado] Regra.
                - AMO-STR-002 [observado] Regra.
                - AMO-STR-003 [observado] Regra sem teste.
                """, marca("AMO-STR-001"), marca("AMO-STR-002")));
    }

    @Test
    @DisplayName("Marca com prefixo reservado ou que nenhuma spec usa é ignorada")
    void prefixoSemSpec() throws IOException {
        assertEquals(List.of(), achados("- AMO-STR-001 [observado] Regra.\n",
                marca("PREFIXO-001"), marca("AMO-OUT-001")));
    }

    @Test
    @DisplayName("TEST-ORFAO: marca de ID que não existe")
    void marcaOrfa() throws IOException {
        assertEquals(List.of("TEST-ORFAO 1"), achados("- AMO-STR-001 [observado] Regra.\n", marca("AMO-STR-002")));
    }

    @Test
    @DisplayName("TEST-FALTA: regra implementada sem teste")
    void implementadaSemTeste() throws IOException {
        assertEquals(List.of("TEST-FALTA 9"), achados("- AMO-STR-001 [implementado] Regra.\n"));
    }

    @Test
    @DisplayName("TEST-STATUS: teste de regra acordada, desejada ou retirada, e de risco")
    void situacaoQueNaoAceitaTeste() throws IOException {
        assertEquals(List.of("TEST-STATUS 1", "TEST-STATUS 1", "TEST-STATUS 1", "TEST-STATUS 1"), achados("""
                - AMO-STR-001 [acordado] Regra.
                - AMO-STR-002 [desejado] Regra.
                - AMO-STR-003 [retirada] Removida: motivo.
                - AMO-STR-SEG-001 [Baixa] [observado] Risco.
                """, marca("AMO-STR-001"), marca("AMO-STR-002"), marca("AMO-STR-003"), marca("AMO-STR-SEG-001")));
    }

    @Test
    @DisplayName("TEST-CAB: arquivo de teste fora do cabeçalho")
    void arquivoForaDoCabecalho() throws IOException {
        String conteudo = RepositorioDeAmostra.cabecalho().replace("`src/test/java/`", "`src/test/java/x/Outro.java`")
                + "- AMO-STR-001 [implementado] Regra.\n";

        assertEquals(List.of("TEST-CAB 1"), new RepositorioDeAmostra(raiz).comSpec("amostra/spec.md", conteudo)
                .achados(new VerificacaoDeTestes(List.of(marca("AMO-STR-001")))));
    }

    @Test
    @DisplayName("O leitor acha as marcas dos métodos, das classes e das aninhadas, e ignora a marca livre")
    void leitorDeMarcas() throws IOException {
        List<MarcaDeTeste> marcas = new LeitorDeMarcasDeTeste(Path.of(""), Path.of("target/test-classes"),
                getClass().getClassLoader()).ler();

        assertTrue(marcas.contains(new MarcaDeTeste(new IdDeRegra("INF-VER", false, "004"),
                "br.leg.go.jatai.assinalegis.VersaoTest",
                Path.of("src/test/java/br/leg/go/jatai/assinalegis/VersaoTest.java"))));
        List<String> daqui = marcas.stream()
                .filter(marca -> marca.arquivo().endsWith("VerificacaoDeTestesTest.java"))
                .map(marca -> marca.id().toString())
                .sorted()
                .toList();
        assertEquals(List.of("AMO-STR-901", "AMO-STR-902", "AMO-STR-903"), daqui);
    }

    /** Alvo do teste do leitor. Não tem teste, e por isso o JUnit não a executa. */
    @Tag("AMO-STR-901")
    @Tag("lento")
    private static class AmostraMarcada {

        @Tag("AMO-STR-902")
        @Tag("AMO-STR-903")
        void metodo() {
        }
    }
}
