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
import org.w3c.dom.Node;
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

import static org.junit.jupiter.api.Assertions.assertAll;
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

    @Test
    @Tag("INF-EMP-026")
    @DisplayName("O .deb leva só o uber-JAR, de pasta própria refeita a cada geração")
    void debLevaSoOUberJarDePastaPropria() throws Exception {
        assertInstaladorDePastaPropria("deb");
    }

    @Test
    @Tag("INF-EMP-026")
    @DisplayName("O MSI leva só o uber-JAR, de pasta própria refeita a cada geração")
    void msiLevaSoOUberJarDePastaPropria() throws Exception {
        assertInstaladorDePastaPropria("windows");
    }

    @Test
    @Tag("INF-EMP-027")
    @DisplayName("O MSI traz o código de atualização fixo e a entrada no menu Iniciar")
    void msiTrazCodigoDeAtualizacaoEMenuIniciar() throws Exception {
        String msi = plugin("windows", "jpackage-maven-plugin") + "/executions/execution/configuration[type='MSI']/";

        assertAll(
                () -> assertEquals(List.of("038DBC9F-F048-3A76-A152-6E26B10E0B9F"), valores(msi + "winUpgradeUuid"),
                        "o código de atualização é o mesmo em toda versão"),
                () -> assertEquals(List.of("true"), valores(msi + "winMenu"), "entrada no menu Iniciar"),
                () -> assertEquals(List.of("${app.name}"), valores(msi + "winMenuGroup"), "grupo no menu Iniciar"));
    }

    private void assertInstaladorDePastaPropria(String perfil) throws Exception {
        String pasta = "${project.build.directory}/instalador";
        String uberJar = "${project.artifactId}-${project.version}-shaded.jar";
        String preparo = plugin(perfil, "maven-antrun-plugin")
                + "/executions/execution[phase='package'][goals/goal='run']/configuration/target/";
        String jpackage = plugin(perfil, "jpackage-maven-plugin") + "/executions/execution/configuration/";

        assertAll(
                () -> assertEquals(List.of(pasta), valores(jpackage + "input"),
                        "o jpackage parte da pasta do instalador"),
                () -> assertEquals(List.of(uberJar), valores(jpackage + "mainJar"),
                        "o JAR principal é o uber-JAR"),
                () -> assertEquals(List.of("delete", "mkdir", "copy"), nomes(preparo + "*"),
                        "a pasta é apagada, recriada e recebe uma cópia só"),
                () -> assertEquals(List.of(pasta), valores(preparo + "delete/@dir"), "a pasta apagada"),
                () -> assertEquals(List.of(pasta), valores(preparo + "mkdir/@dir"), "a pasta recriada"),
                () -> assertEquals(List.of("${project.build.directory}/" + uberJar), valores(preparo + "copy/@file"),
                        "só o uber-JAR é copiado"),
                () -> assertEquals(List.of(pasta), valores(preparo + "copy/@todir"), "o destino da cópia"));
    }

    private static String plugin(String perfil, String artefato) {
        return "/project/profiles/profile[id='" + perfil + "']/build/plugins/plugin[artifactId='" + artefato + "']";
    }

    private List<String> bibliotecasProibidas()
            throws IOException, ParserConfigurationException, SAXException, XPathExpressionException {
        return valores("/project/build/plugins/plugin[artifactId='maven-enforcer-plugin']"
                + "/executions/execution[goals/goal='enforce']"
                + "/configuration/rules/bannedDependencies/excludes/exclude");
    }

    private List<String> valores(String caminho)
            throws IOException, ParserConfigurationException, SAXException, XPathExpressionException {
        return nosDoPom(caminho).stream().map(no -> no.getTextContent().strip()).toList();
    }

    private List<String> nomes(String caminho)
            throws IOException, ParserConfigurationException, SAXException, XPathExpressionException {
        return nosDoPom(caminho).stream().map(Node::getNodeName).toList();
    }

    private List<Node> nosDoPom(String caminho)
            throws IOException, ParserConfigurationException, SAXException, XPathExpressionException {
        DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        Document pom = fabrica.newDocumentBuilder().parse(POM.toFile());

        NodeList encontrados = (NodeList) XPathFactory.newInstance().newXPath()
                .evaluate(caminho, pom, XPathConstants.NODESET);

        List<Node> nos = new ArrayList<>();
        for (int i = 0; i < encontrados.getLength(); i++) {
            nos.add(encontrados.item(i));
        }
        return nos;
    }

    private ModuleDescriptor descritor() throws IOException {
        try (InputStream entrada = Files.newInputStream(DESCRITOR)) {
            return ModuleDescriptor.read(entrada);
        }
    }
}
