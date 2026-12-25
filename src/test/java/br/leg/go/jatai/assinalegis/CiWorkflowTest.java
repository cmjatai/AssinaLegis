package br.leg.go.jatai.assinalegis;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regras da spec {@code docs/specs/infra/versionamento.md} sobre o CI. O workflow é conferido como
 * texto: quem o executa é o GitHub. Lê os arquivos da raiz do projeto, a pasta corrente do Maven.
 */
@DisplayName("Workflow do CI")
class CiWorkflowTest {

    private static final Path RAIZ = Path.of("");

    private final LeitorDeWorkflow ci = new LeitorDeWorkflow(RAIZ.resolve(".github/workflows/ci.yml"));

    @Test
    @Tag("INF-VER-030")
    @DisplayName("O CI roda no push em qualquer branch e no PR para o main")
    void rodaNoPushEmQualquerBranchENoPrParaOMain() throws IOException {
        assertEquals("""
                on:
                  push:
                    branches: ['**']
                  pull_request:
                    branches: [main]""", ci.bloco("on"));
    }

    @Test
    @Tag("INF-VER-030")
    @DisplayName("O job verify roda mvn -B verify em Linux")
    void verifyRodaEmLinux() throws IOException {
        String verify = ci.job("verify");

        assertTrue(verify.contains("runs-on: ubuntu-latest"), verify);
        assertTrue(verify.contains("- run: mvn -B verify\n") || verify.endsWith("- run: mvn -B verify"), verify);
    }

    @Test
    @Tag("INF-VER-030")
    @DisplayName("O JDK do CI é o da versão de java.version do pom.xml")
    void jdkDoCiEODoPom() throws IOException {
        String pom = Files.readString(RAIZ.resolve("pom.xml"));
        List<String> doPom = capturas(pom, "<java\\.version>(\\d+)</java\\.version>");
        List<String> doCi = capturas(ci.texto(), "java-version:\\s*'?([^'\\s]+)'?");

        assertEquals(1, doPom.size(), "java.version no pom.xml");
        assertEquals(doPom, doCi);
    }

    @Test
    @Tag("INF-VER-031")
    @DisplayName("A tag só é criada no push no main, depois do verify")
    void tagDependeDoVerifyEDoMain() throws IOException {
        String tag = ci.job("tag");

        assertTrue(tag.contains("needs: verify"), tag);
        assertTrue(tag.contains("if: github.event_name == 'push' && github.ref == 'refs/heads/main'"), tag);
    }

    @Test
    @Tag("INF-VER-031")
    @DisplayName("Execução nova não cancela a do main, que cria a tag")
    void execucaoDoMainNaoECancelada() throws IOException {
        assertTrue(ci.bloco("concurrency").contains(
                "cancel-in-progress: ${{ github.ref != 'refs/heads/main' }}"), ci.bloco("concurrency"));
    }

    @Test
    @Tag("INF-VER-031")
    @DisplayName("Tag que já existe não é recriada nem derruba o job")
    void tagExistenteNaoFalha() throws IOException {
        String tag = ci.job("tag");
        Matcher desvio = Pattern.compile(
                        "if git ls-remote --exit-code --tags origin \"refs/tags/v\\$V\".*?; then\n"
                                + "(.*?)\n\\s*else\n(.*?)\n\\s*fi\\b", Pattern.DOTALL)
                .matcher(tag);

        assertTrue(desvio.find(), "Sem o desvio pela existência da tag:\n" + tag);
        assertFalse(desvio.group(1).contains("git tag"), "Cria a tag que já existe");
        assertFalse(desvio.group(1).contains("exit"), "Sai com erro quando a tag existe");
        assertTrue(desvio.group(2).contains("git tag \"v$V\""), "Não cria a tag que falta");
        assertTrue(desvio.group(2).contains("git push origin \"v$V\""), "Não envia a tag criada");
    }

    @Test
    @Tag("INF-VER-032")
    @DisplayName("O CI não gera nem publica instalador")
    void naoGeraNemPublicaInstalador() throws IOException {
        String texto = ci.texto();

        for (String proibido : List.of("-Pdeb", "-Pwindows", "jpackage", "gh release")) {
            assertFalse(texto.contains(proibido), "O workflow tem " + proibido);
        }
        for (String action : capturas(texto, "uses:\\s*(\\S+)")) {
            assertTrue(action.matches("actions/(checkout|setup-java)@v\\d+"),
                    "Action fora da lista ou sem a versão maior: " + action);
        }
    }

    @Test
    @Tag("INF-VER-050")
    @DisplayName("Só o job da tag tem permissão de escrita")
    void soOJobDaTagEscreve() throws IOException {
        String texto = ci.texto();

        assertEquals("""
                permissions:
                  contents: read""", ci.bloco("permissions"));
        assertEquals(List.of("contents"), capturas(texto, "([\\w-]+):\\s*write\\b"));
        assertFalse(texto.contains("write-all"), "O workflow tem write-all");
        assertTrue(ci.job("tag").contains("contents: write"), "A escrita não está no job da tag");
    }

    @Test
    @Tag("INF-VER-051")
    @DisplayName("O CI não usa pull_request_target")
    void naoUsaPullRequestTarget() throws IOException {
        assertFalse(ci.texto().contains("pull_request_target"));
    }

    @Test
    @Tag("INF-VER-052")
    @DisplayName("O CI não usa segredo além do GITHUB_TOKEN")
    void naoUsaOutroSegredo() throws IOException {
        String semOPermitido = ci.texto().replace("secrets.GITHUB_TOKEN", "");

        assertFalse(Pattern.compile("\\bsecrets\\b").matcher(semOPermitido).find(),
                "O workflow usa outro segredo");
    }

    private static List<String> capturas(String texto, String expressao) {
        return Pattern.compile(expressao).matcher(texto).results().map(r -> r.group(1)).toList();
    }

    /**
     * Adapter: apresenta o texto do workflow, sem os comentários, pelos blocos que os testes consultam.
     * Um bloco vai da linha da chave até a próxima linha com recuo igual ou menor.
     */
    private static final class LeitorDeWorkflow {

        private final Path arquivo;

        LeitorDeWorkflow(Path arquivo) {
            this.arquivo = arquivo;
        }

        String texto() throws IOException {
            return String.join("\n", linhas());
        }

        /** O bloco de uma chave da raiz, como {@code on} ou {@code permissions}. */
        String bloco(String chave) throws IOException {
            return bloco(chave, 0);
        }

        /** O bloco de um job. */
        String job(String nome) throws IOException {
            return bloco(nome, 2);
        }

        private String bloco(String chave, int recuo) throws IOException {
            String inicio = " ".repeat(recuo) + chave + ":";
            List<String> bloco = new ArrayList<>();
            for (String linha : linhas()) {
                if (bloco.isEmpty()) {
                    if (linha.equals(inicio)) {
                        bloco.add(linha);
                    }
                } else if (recuoDe(linha) > recuo) {
                    bloco.add(linha);
                } else {
                    break;
                }
            }
            assertFalse(bloco.isEmpty(), "O workflow não tem o bloco " + chave);
            return String.join("\n", bloco);
        }

        private List<String> linhas() throws IOException {
            return Files.readAllLines(arquivo).stream()
                    .map(linha -> linha.replaceFirst("(^|\\s+)#.*$", ""))
                    .filter(linha -> !linha.isBlank())
                    .toList();
        }

        private static int recuoDe(String linha) {
            return linha.length() - linha.stripLeading().length();
        }
    }
}
