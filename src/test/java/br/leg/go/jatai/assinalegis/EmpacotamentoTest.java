package br.leg.go.jatai.assinalegis;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;

import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regras da spec de empacotamento. Lê o {@code pom.xml} e o que o Maven gerou, a partir da raiz do
 * projeto, a pasta corrente dele.
 */
@DisplayName("Empacotamento")
class EmpacotamentoTest {

    private static final Path DESCRITOR = Path.of("target", "classes", "module-info.class");

    private static final Path POM = Path.of("pom.xml");

    @Test
    @Tag("INF-EMP-028")
    @DisplayName("O módulo não exige java.net.http")
    void moduloSoExigeOQueOProgramaUsa() throws IOException {
        Set<String> foraDeUso = Set.of("java.net.http");

        List<String> exigidos = descritor().requires().stream()
                .map(ModuleDescriptor.Requires::name)
                .filter(foraDeUso::contains)
                .sorted()
                .toList();

        assertEquals(List.of(), exigidos, "o módulo só exige o que o programa usa");
    }

    @Test
    @Tag("INF-EMP-029")
    @DisplayName("O build recusa biblioteca de teste no programa entregue")
    void buildRecusaBibliotecaDeTesteNoProgramaEntregue() throws Exception {
        List<String> exigidas = Stream.of("org.junit*", "junit", "org.testfx", "org.apiguardian", "org.opentest4j")
                .flatMap(grupo -> Stream.of("compile", "runtime").map(escopo -> grupo + ":*:*:*:" + escopo))
                .toList();

        List<String> faltam = new ArrayList<>(exigidas);
        faltam.removeAll(bibliotecasProibidas());

        assertEquals(List.of(), faltam, "o maven-enforcer recusa biblioteca de teste em compile e runtime");
    }

    private List<String> bibliotecasProibidas()
            throws IOException, ParserConfigurationException, SAXException, XPathExpressionException {
        DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        Document pom = fabrica.newDocumentBuilder().parse(POM.toFile());

        NodeList proibidas = (NodeList) XPathFactory.newInstance().newXPath().evaluate(
                "/project/build/plugins/plugin[artifactId='maven-enforcer-plugin']"
                        + "/executions/execution[goals/goal='enforce']"
                        + "/configuration/rules/bannedDependencies/excludes/exclude",
                pom, XPathConstants.NODESET);

        List<String> padroes = new ArrayList<>();
        for (int i = 0; i < proibidas.getLength(); i++) {
            padroes.add(proibidas.item(i).getTextContent().strip());
        }
        return padroes;
    }

    private ModuleDescriptor descritor() throws IOException {
        try (InputStream entrada = Files.newInputStream(DESCRITOR)) {
            return ModuleDescriptor.read(entrada);
        }
    }
}
