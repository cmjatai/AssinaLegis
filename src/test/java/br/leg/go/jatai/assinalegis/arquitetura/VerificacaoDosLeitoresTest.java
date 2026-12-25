package br.leg.go.jatai.assinalegis.arquitetura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.spi.ToolProvider;

import static br.leg.go.jatai.assinalegis.arquitetura.Amostra.R;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Leitores das regras")
class VerificacaoDosLeitoresTest {

    @TempDir
    Path pasta;

    private final LeitorDeDependencias jdeps =
            new LeitorDeDependencias(ToolProvider.findFirst("jdeps").orElseThrow());

    @Test
    @DisplayName("O jdeps acusa o mesmo pacote e o JDK, e a classe interna conta como a de topo")
    void dependencias() {
        Path classes = new CompiladorDeAmostra(pasta).compilar(
                "package " + R + "ui;\npublic class Tela { class Interna { Outra o; Thread t; } }",
                "package " + R + "ui;\npublic class Outra {}");

        List<Dependencia> lidas = jdeps.ler(classes.resolve("br"));

        assertTrue(lidas.contains(new Dependencia(R + "ui.Tela", R + "ui.Outra")), lidas.toString());
        assertTrue(lidas.contains(new Dependencia(R + "ui.Tela", "java.lang.Thread")), lidas.toString());
    }

    @Test
    @DisplayName("Todo fx:controller é lido, com o pacote da pasta, e o comentado não conta")
    void telas() throws IOException {
        Path fxml = Files.createDirectories(pasta.resolve("a/b")).resolve("tela.fxml");
        Files.writeString(fxml, "<!-- fx:controller=\"x.Velha\" -->\n<VBox fx:controller=\"a.b.Tela\"/>");

        List<Tela> telas = new LeitorDoProjeto(jdeps, ClassLoader.getPlatformClassLoader()).telas(pasta);

        assertEquals(List.of(new Tela("a/b/tela.fxml", "a.b", "a.b.Tela")), telas);
    }
}
