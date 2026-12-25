package br.leg.go.jatai.assinalegis.specs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Verificação das referências")
class VerificacaoDeReferenciasTest {

    private static final String REGRAS = """
            - AMO-STR-001 [observado] Regra.
            - AMO-STR-002 [observado] Regra.
            - AMO-STR-003 [retirada] Substituída por AMO-STR-001.
            """;

    @TempDir
    Path raiz;

    private List<Referencia> referencias() throws IOException {
        return new LeitorDeReferencias(raiz, List.of(Path.of("src"), Path.of("docs"), Path.of("sumiu.md"))).ler();
    }

    private List<String> citadosEm(String texto) throws IOException {
        new RepositorioDeAmostra(raiz).com("src/A.java", texto);
        return referencias().stream().map(citada -> citada.id() + ":" + citada.linha()).toList();
    }

    private List<String> achados(String texto) throws IOException {
        RepositorioDeAmostra repositorio = new RepositorioDeAmostra(raiz).comSpec(REGRAS).com("src/A.java", texto);
        return repositorio.achados(new VerificacaoDeReferencias(referencias()));
    }

    @Test
    @DisplayName("As abreviações contam com o prefixo do ID completo, e do intervalo contam as pontas")
    void abreviacoes() throws IOException {
        assertEquals(List.of("AMO-STR-003:1", "AMO-STR-004:1", "AMO-STR-010:2", "AMO-STR-SEG-001:3",
                "AMO-STR-SEG-006:3"), citadosEm("AMO-STR-003, 004 e\n010.\nAMO-STR-SEG-001 a 006"));
    }

    @Test
    @DisplayName("Número que não é de regra não entra na abreviação")
    void numeroQueNaoERegra() throws IOException {
        assertEquals(List.of("AMO-STR-003:1", "AMO-STR-004:2"),
                citadosEm("AMO-STR-003, 2026\nAMO-STR-004 e 123.456 linhas\nSHA-1 AMO-STR-0055 xAMO-STR-006"));
    }

    @Test
    @DisplayName("Arquivo que não é texto é pulado")
    void arquivoBinario() throws IOException {
        Files.createDirectories(raiz.resolve("src"));
        Files.write(raiz.resolve("src/icone.png"), new byte[] {(byte) 0x89, 'P', 'N', 'G', (byte) 0xff});

        assertEquals(List.of(), referencias());
    }

    @Test
    @DisplayName("Referência a regra que vale, e prefixo que nenhuma spec usa, não têm achado")
    void casoLimpo() throws IOException {
        assertEquals(List.of(), achados("// AMO-STR-001 e 002, PREFIXO-009, SHA-256 e AMO-OUT-009"));
    }

    @Test
    @DisplayName("REF-ORFA: ID que não existe, inclusive abreviado")
    void referenciaOrfa() throws IOException {
        assertEquals(List.of("REF-ORFA 2", "REF-ORFA 3"), achados("// ok\n// AMO-STR-009\n// AMO-STR-001 a 008"));
    }

    @Test
    @DisplayName("REF-RETIRADO: regra retirada citada fora de docs/specs")
    void referenciaARetirada() throws IOException {
        assertEquals(List.of("REF-RETIRADO 1"), achados("// AMO-STR-003"));
    }
}
