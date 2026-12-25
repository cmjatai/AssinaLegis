package br.leg.go.jatai.assinalegis.specs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Verificação das evidências")
class VerificacaoDeEvidenciasTest {

    private final ResolvedorDeSimbolo resolvedor = new ResolvedorDeSimbolo(getClass().getClassLoader());

    /** Confere os símbolos em classes reais do projeto, inclusive um controller, que não é inicializado. */
    @Nested
    @DisplayName("Símbolo na classe compilada")
    class Simbolo {

        private static final String PACOTE = "src/main/java/br/leg/go/jatai/assinalegis/";

        private Optional<String> problema(String arquivo, String simbolo) {
            return resolvedor.problema(Path.of(PACOTE + arquivo), simbolo);
        }

        @Test
        @DisplayName("Classe, sobrecarga, campo, tipo aninhado e constante de enum existem")
        void simbolosQueExistem() {
            assertAll(
                    () -> assertEquals(Optional.empty(), problema("TokenService.java", "TokenService")),
                    () -> assertEquals(Optional.empty(), problema("TokenService.java", "TokenService.getKeyStore")),
                    () -> assertEquals(Optional.empty(),
                            problema("AssinaturaService.java", "AssinaturaService.SCALE_FACTOR_PDF")),
                    () -> assertEquals(Optional.empty(), problema("DocumentViewerController.java",
                            "DocumentViewerController.SignableItem")),
                    () -> assertEquals(Optional.empty(), problema("DocumentViewerController.java",
                            "DocumentViewerController.SignableItem.isSelected")),
                    () -> assertEquals(Optional.empty(), problema("DocumentViewerController.java",
                            "DocumentViewerController.ViewMode.M1")));
        }

        @Test
        @DisplayName("Membro, tipo aninhado e classe que não existem são acusados")
        void simbolosQueNaoExistem() {
            assertAll(
                    () -> assertTrue(problema("TokenService.java", "TokenService.sumiu").isPresent()),
                    () -> assertTrue(problema("TokenService.java", "TokenService.Sumiu.getKeyStore").isPresent()),
                    () -> assertTrue(problema("TokenService.java", "TokenService.getKeyStore.sumiu").isPresent()),
                    () -> assertTrue(problema("TokenService.java", "getKeyStore").isPresent()),
                    () -> assertTrue(problema("TokenService.java", "TokenService.").isPresent()));
        }

        @Test
        @DisplayName("Construtor não é símbolo")
        void construtorNaoESimbolo() {
            assertTrue(problema("TokenService.java", "TokenService.TokenService").isPresent());
        }

        @Test
        @DisplayName("Classe que não carrega vira problema com a causa, e não exceção")
        void classeQueNaoCarrega() {
            assertTrue(problema("Sumiu.java", "Sumiu").orElseThrow().contains("ClassNotFoundException"));
        }

        @Test
        @DisplayName("Arquivo Java fora das pastas de fontes é acusado")
        void foraDasFontes() {
            assertTrue(resolvedor.problema(Path.of("olds/A.java"), "A").isPresent());
        }
    }

    @Nested
    @DisplayName("Evidência na spec")
    class NaSpec {

        private static final String TOKEN_SERVICE = "src/main/java/br/leg/go/jatai/assinalegis/TokenService.java";

        @TempDir
        Path raiz;

        /** O {@code pom.xml} da amostra tem duas linhas. O fonte só precisa existir: a classe é a real. */
        private List<String> achados(String corpo) throws IOException {
            return new RepositorioDeAmostra(raiz).com(TOKEN_SERVICE, "").com("src/main/java/module-info.java", "a\n")
                    .comSpec(corpo).achados(new VerificacaoDeEvidencias(resolvedor));
        }

        @Test
        @DisplayName("Evidência que existe, e as isenções, não têm achado")
        void casoLimpo() throws IOException {
            assertEquals(List.of(), achados("""
                    - AMO-STR-001 [observado] Regra. Evidência: `pom.xml:1-2`, `src/main/java/module-info.java:1`.
                    - AMO-STR-002 [implementado] Regra. Evidência: `%s::TokenService.getKeyStore`.
                    - AMO-STR-003 [desejado] Regra. Evidência: a criar.
                    - AMO-STR-004 [acordado] Regra. Evidência: a criar.
                    - AMO-STR-005 [retirada] Removida: motivo.
                    """.formatted(TOKEN_SERVICE)));
        }

        @Test
        @DisplayName("SPEC-EVID: sem evidência, ou \"a criar\" no que já existe")
        void semEvidencia() throws IOException {
            assertEquals(List.of("SPEC-EVID 9", "SPEC-EVID 10", "SPEC-EVID 11", "SPEC-EVID 12"), achados("""
                    - AMO-STR-001 [acordado] Regra.
                    - AMO-STR-002 [observado] Regra. Evidência: a criar.
                    - AMO-STR-003 [implementado] Regra. Evidência: a criar.
                    - AMO-STR-SEG-001 [Baixa] [observado] Risco.
                    """));
        }

        @Test
        @DisplayName("SPEC-EVID: arquivo, linha ou símbolo que não existe")
        void evidenciaInexistente() throws IOException {
            assertEquals(List.of("SPEC-EVID 9", "SPEC-EVID 10", "SPEC-EVID 11", "SPEC-EVID 12"), achados("""
                    - AMO-STR-001 [observado] Regra. Evidência: `sumiu.xml:1`.
                    - AMO-STR-002 [observado] Regra. Evidência: `pom.xml:3`.
                    - AMO-STR-003 [observado] Regra. Evidência: `pom.xml:2-1`.
                    - AMO-STR-004 [observado] Regra. Evidência: `%s::TokenService.sumiu`.
                    """.formatted(TOKEN_SERVICE)));
        }

        @Test
        @DisplayName("SPEC-EVID: linha em arquivo Java e símbolo fora dele")
        void formaTrocada() throws IOException {
            assertEquals(List.of("SPEC-EVID 9", "SPEC-EVID 10"), achados("""
                    - AMO-STR-001 [observado] Regra. Evidência: `%s:1`.
                    - AMO-STR-002 [observado] Regra. Evidência: `pom.xml::project`.
                    """.formatted(TOKEN_SERVICE)));
        }
    }
}
