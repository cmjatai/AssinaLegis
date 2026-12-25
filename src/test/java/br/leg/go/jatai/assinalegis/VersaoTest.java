package br.leg.go.jatai.assinalegis;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regras da spec {@code docs/specs/infra/versionamento.md}: a versão mora num lugar só e o registro
 * de mudanças a acompanha. Lê os arquivos da raiz do projeto, a pasta corrente do Maven.
 */
@DisplayName("Versão única")
class VersaoTest {

    private static final Path RAIZ = Path.of("");

    private final LeitorDePom pom = new LeitorDePom(RAIZ.resolve("pom.xml"));
    private final LeitorDeChangelog changelog = new LeitorDeChangelog(RAIZ.resolve("CHANGELOG.md"));

    @Test
    @Tag("INF-VER-004")
    @DisplayName("A versão do pom.xml tem três números e nenhum sufixo")
    void versaoTemTresNumerosSemSufixo() throws Exception {
        String versao = pom.versao();

        assertTrue(versao.matches("\\d+\\.\\d+\\.\\d+"), "Versão fora do formato: " + versao);
    }

    @Test
    @Tag("INF-VER-005")
    @DisplayName("Os perfis de instalador leem a versão de ${project.version}")
    void instaladoresLeemAVersaoDoProjeto() throws Exception {
        List<String> appVersions = pom.appVersions();

        assertFalse(appVersions.isEmpty(), "Nenhum <appVersion> no pom.xml");
        for (String appVersion : appVersions) {
            assertEquals("${project.version}", appVersion, "<appVersion> com valor próprio");
        }
    }

    @Test
    @Tag("INF-VER-010")
    @DisplayName("O CHANGELOG.md começa pela seção da próxima versão")
    void changelogComecaPelaProximaVersao() throws Exception {
        assertEquals(Optional.of("Próxima versão"), changelog.primeiraSecao());
    }

    @Test
    @Tag("INF-VER-012")
    @DisplayName("A primeira seção numerada do CHANGELOG.md é a da versão do pom.xml")
    void primeiraSecaoNumeradaEAVersaoDoPom() throws Exception {
        assertEquals(Optional.of(pom.versao()), changelog.primeiraVersao());
    }

    /** Adapter: apresenta a árvore DOM do {@code pom.xml} pelas consultas que os testes fazem. */
    private static final class LeitorDePom {

        private final Path arquivo;

        LeitorDePom(Path arquivo) {
            this.arquivo = arquivo;
        }

        /** O {@code <version>} do próprio projeto: filho direto da raiz, e não o de uma dependência. */
        String versao() throws Exception {
            NodeList filhos = ler().getDocumentElement().getChildNodes();
            for (int i = 0; i < filhos.getLength(); i++) {
                if (filhos.item(i) instanceof Element filho && filho.getTagName().equals("version")) {
                    return filho.getTextContent().strip();
                }
            }
            throw new IllegalStateException("O pom.xml não tem <version> do projeto");
        }

        /** Os {@code <appVersion>} de todos os perfis. */
        List<String> appVersions() throws Exception {
            NodeList nos = ler().getElementsByTagName("appVersion");
            List<String> valores = new ArrayList<>();
            for (int i = 0; i < nos.getLength(); i++) {
                valores.add(nos.item(i).getTextContent().strip());
            }
            return valores;
        }

        private Document ler() throws Exception {
            return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(arquivo.toFile());
        }
    }

    /** Adapter: apresenta o texto do {@code CHANGELOG.md} como a lista das suas seções. */
    private static final class LeitorDeChangelog {

        private static final String MARCA_DE_SECAO = "## ";

        private final Path arquivo;

        LeitorDeChangelog(Path arquivo) {
            this.arquivo = arquivo;
        }

        /** O título da primeira seção, sem a marca. */
        Optional<String> primeiraSecao() throws IOException {
            return secoes().stream().findFirst();
        }

        /** O número da primeira seção numerada, sem a data. */
        Optional<String> primeiraVersao() throws IOException {
            return secoes().stream()
                    .filter(secao -> secao.matches("\\d.*"))
                    .map(secao -> secao.split("\\s", 2)[0])
                    .findFirst();
        }

        private List<String> secoes() throws IOException {
            return Files.readAllLines(arquivo).stream()
                    .filter(linha -> linha.startsWith(MARCA_DE_SECAO))
                    .map(linha -> linha.substring(MARCA_DE_SECAO.length()).strip())
                    .toList();
        }
    }
}
