package br.leg.go.jatai.assinalegis.specs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * A checagem das specs no repositório real, descrita em {@code docs/specs/README.md}. Roda na raiz do
 * projeto, a pasta corrente do Maven, e falha com um achado por linha:
 * {@code CÓDIGO arquivo:linha mensagem}.
 */
@DisplayName("Checagem das specs")
class SpecsCheckTest {

    private static final Path RAIZ = Path.of("");

    /** Onde se procuram citações de ID. */
    private static final List<Path> ORIGENS = Stream.of("src", "docs", "packaging", ".claude/skills",
            ".github/workflows", "pom.xml", "CLAUDE.md", "README.md", "CHANGELOG.md").map(Path::of).toList();

    @Test
    @DisplayName("As specs, os testes e as referências do repositório não têm achado")
    void repositorioSemAchados() throws IOException {
        ClassLoader carregador = getClass().getClassLoader();
        SpecsCheck check = new SpecsCheck(new RepositorioDeSpecs(RAIZ, new LeitorDeSpecs()), List.of(
                new VerificacaoDeIds(),
                new VerificacaoDeCabecalho(),
                new VerificacaoDeIndice(),
                new VerificacaoDeEvidencias(new ResolvedorDeSimbolo(carregador)),
                new VerificacaoDeTestes(
                        new LeitorDeMarcasDeTeste(RAIZ, Path.of("target/test-classes"), carregador).ler()),
                new VerificacaoDeReferencias(new LeitorDeReferencias(RAIZ, ORIGENS).ler()),
                new VerificacaoDeRiscos(new FabricaDeAmbiente(RAIZ, System.getenv()).criar())));

        List<Achado> achados = check.conferir();

        if (!achados.isEmpty()) {
            fail(achados.size() + " achado(s) na checagem das specs:\n"
                    + achados.stream().map(Achado::toString).collect(Collectors.joining("\n")));
        }
    }
}
