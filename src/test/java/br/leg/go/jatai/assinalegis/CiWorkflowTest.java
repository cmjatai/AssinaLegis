package br.leg.go.jatai.assinalegis;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Regras da spec {@code docs/specs/infra/versionamento.md} sobre o CI. O workflow é conferido como
 * texto, e os scripts dos passos rodam no {@code bash}, com {@code git} e {@code mvn} falsos. Lê os
 * arquivos da raiz do projeto, a pasta corrente do Maven.
 */
@DisplayName("Workflow do CI")
class CiWorkflowTest {

    private static final Path RAIZ = Path.of("");
    private static final Path BASH = Path.of("/bin/bash");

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
    @Tag("INF-VER-031")
    @DisplayName("O verify exporta a versão, e o job da tag a recebe por env, sem rodar o Maven")
    void tagRecebeAVersaoDoVerify() throws IOException {
        String verify = ci.job("verify");
        String tag = ci.job("tag");

        assertTrue(verify.contains("versao: ${{ steps.versao.outputs.versao }}"), verify);
        assertTrue(verify.contains("id: versao"), verify);
        assertTrue(tag.contains("V: ${{ needs.verify.outputs.versao }}"), tag);
        assertFalse(tag.contains("mvn"), "O job da tag roda o Maven");
        assertFalse(ci.script("verify").contains("${{"), "Expressão dentro do script do verify");
        assertFalse(ci.script("tag").contains("${{"), "Expressão dentro do script da tag");
    }

    @Test
    @Tag("INF-VER-031")
    @DisplayName("Os dois jobs têm tempo máximo")
    void jobsTemTempoMaximo() throws IOException {
        for (String job : List.of("verify", "tag")) {
            assertEquals(1, capturas(ci.job(job), "\\n    timeout-minutes: (\\d+)").size(), job);
        }
    }

    @Test
    @Tag("INF-VER-031")
    @DisplayName("Versão no formato cria e envia a tag que falta")
    void versaoBoaCriaATag(@TempDir Path pasta) throws Exception {
        Execucao execucao = rodaScriptDaTag(pasta, "1.2.0", false);

        assertEquals(0, execucao.saida(), execucao.log());
        assertEquals(List.of("ls-remote --exit-code --tags origin refs/tags/v1.2.0",
                "tag v1.2.0", "push origin v1.2.0"), execucao.chamadas());
    }

    @Test
    @Tag("INF-VER-031")
    @DisplayName("Com a tag já criada, o script só consulta")
    void tagExistenteSoConsulta(@TempDir Path pasta) throws Exception {
        Execucao execucao = rodaScriptDaTag(pasta, "1.2.0", true);

        assertEquals(0, execucao.saida(), execucao.log());
        assertTrue(execucao.log().contains("já existe"), execucao.log());
        assertEquals(List.of("ls-remote --exit-code --tags origin refs/tags/v1.2.0"), execucao.chamadas());
    }

    @Test
    @Tag("INF-VER-031")
    @DisplayName("Versão fora do formato falha com o valor no log, antes de chamar o git")
    void versaoForaDoFormatoFalha(@TempDir Path pasta) throws Exception {
        for (String versao : List.of("", "1.2", "1.2.0-SNAPSHOT", "1.2.0\n1.2.1", "1.2.0\n")) {
            Execucao execucao = rodaScriptDaTag(pasta, versao, false);

            assertNotEquals(0, execucao.saida(), "Aceitou a versão " + versao);
            assertTrue(execucao.log().startsWith("::error::")
                    && execucao.log().contains("'" + versao.replace("\n", "%0A") + "'"), execucao.log());
            assertEquals(List.of(), execucao.chamadas(), "Chamou o git com a versão " + versao);
        }
    }

    @Test
    @Tag("INF-VER-031")
    @DisplayName("O verify grava a versão lida pelo Maven na saída do passo")
    void verifyGravaAVersao(@TempDir Path pasta) throws Exception {
        Execucao execucao = roda(pasta, "verify", "mvn", "printf 1.2.0", "");

        assertEquals(0, execucao.saida(), execucao.log());
        assertEquals("versao=1.2.0\n", Files.readString(pasta.resolve("saidas")));
    }

    @Test
    @Tag("INF-VER-031")
    @DisplayName("Falha do Maven ao ler a versão derruba o verify, com o erro no log")
    void falhaDoMavenAoLerAVersaoAparece(@TempDir Path pasta) throws Exception {
        Execucao execucao = roda(pasta, "verify", "mvn", "echo '[ERROR] sem o plugin'; exit 1", "");

        assertNotEquals(0, execucao.saida(), execucao.log());
        assertTrue(execucao.log().contains("[ERROR] sem o plugin"), execucao.log());
        assertTrue(execucao.log().contains("::error::"), execucao.log());
        assertFalse(Files.exists(pasta.resolve("saidas")), "Gravou versão apesar da falha");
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

    private Execucao rodaScriptDaTag(Path pasta, String versao, boolean tagExiste) throws Exception {
        // git ls-remote --exit-code sai com 2 quando não acha a referência.
        String git = "[ \"$1\" != ls-remote ] || exit " + (tagExiste ? 0 : 2);
        return roda(pasta, "tag", "git", git, versao);
    }

    /**
     * Roda o script do passo do job como o GitHub o roda ({@code bash -e}). O {@code PATH} só tem o
     * programa falso, que anota os argumentos de cada chamada e executa o corpo dado.
     */
    private Execucao roda(Path pasta, String job, String programa, String corpo, String versao)
            throws Exception {
        assumeTrue(Files.isExecutable(BASH), "Sistema sem bash");
        Path bin = Files.createDirectories(pasta.resolve("bin"));
        Path falso = Files.writeString(bin.resolve(programa),
                "#!/bin/sh\necho \"$*\" >> \"$CHAMADAS\"\n" + corpo + "\n");
        Files.setPosixFilePermissions(falso, PosixFilePermissions.fromString("rwx------"));
        Path script = Files.writeString(pasta.resolve("passo.sh"), ci.script(job));
        Path chamadas = pasta.resolve("chamadas");
        Files.deleteIfExists(chamadas);
        Path log = pasta.resolve("log");

        ProcessBuilder builder = new ProcessBuilder(BASH.toString(), "-e", script.toString())
                .directory(pasta.toFile())
                .redirectErrorStream(true)
                .redirectOutput(log.toFile());
        builder.environment().clear();
        builder.environment().put("PATH", bin.toAbsolutePath().toString());
        builder.environment().put("CHAMADAS", chamadas.toAbsolutePath().toString());
        builder.environment().put("GITHUB_OUTPUT", pasta.resolve("saidas").toAbsolutePath().toString());
        builder.environment().put("V", versao);
        Process processo = builder.start();
        boolean terminou = processo.waitFor(30, TimeUnit.SECONDS);
        if (!terminou) {
            processo.destroyForcibly();
        }
        assertTrue(terminou, "O script do job " + job + " não terminou");

        return new Execucao(processo.exitValue(), Files.readString(log),
                Files.exists(chamadas) ? Files.readAllLines(chamadas) : List.of());
    }

    private record Execucao(int saida, String log, List<String> chamadas) {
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

        /** O script do único passo do job escrito em bloco ({@code run: |}), sem o recuo. */
        String script(String job) throws IOException {
            List<String> script = new ArrayList<>();
            int recuoDoRun = -1;
            int blocos = 0;
            for (String linha : job(job).split("\n")) {
                if (linha.strip().equals("run: |")) {
                    recuoDoRun = recuoDe(linha);
                    blocos++;
                } else if (recuoDoRun >= 0 && recuoDe(linha) > recuoDoRun) {
                    script.add(linha.substring(recuoDoRun + 2));
                } else {
                    recuoDoRun = -1;
                }
            }
            assertEquals(1, blocos, "Passos com run em bloco no job " + job);
            return String.join("\n", script) + "\n";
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
