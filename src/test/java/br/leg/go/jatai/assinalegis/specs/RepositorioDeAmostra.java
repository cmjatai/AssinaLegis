package br.leg.go.jatai.assinalegis.specs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Builder: monta numa pasta temporária um repositório pequeno, com specs e índice. As amostras usam o
 * prefixo {@code AMO-STR}, que nenhuma spec real tem: a checagem do repositório o ignora nas citações.
 */
class RepositorioDeAmostra {

    static final Path SPEC = Path.of("docs/specs/amostra/spec.md");

    private static final String CABECALHO = """
            # Amostra: spec

            Status: acordado
            Última verificação: 2026-12-25 (commit `abc1234`)
            Código principal: `pom.xml`
            Testes: `src/test/java/`
            Quando ler: Antes de testar a checagem.

            """;

    private final Path raiz;
    private final StringBuilder indice = new StringBuilder("# Specs\n\n## Índice\n\n| Spec | Prefixo |\n| --- | --- |\n");

    RepositorioDeAmostra(Path raiz) throws IOException {
        this.raiz = raiz;
        com("pom.xml", "<project>\n</project>\n");
        com("src/test/java/.gitkeep", "");
        com(AcervoDeSpecs.INDICE.toString(), indice.toString());
    }

    /** Grava um arquivo qualquer. */
    final RepositorioDeAmostra com(String caminho, String conteudo) throws IOException {
        Path arquivo = raiz.resolve(caminho);
        Files.createDirectories(arquivo.getParent());
        Files.writeString(arquivo, conteudo);
        return this;
    }

    /** Grava a spec de amostra, com cabeçalho válido e a linha dela no índice. */
    RepositorioDeAmostra comSpec(String corpo) throws IOException {
        return comSpec("amostra/spec.md", CABECALHO + corpo);
    }

    /** Grava uma spec com o conteúdo inteiro dado, e a linha dela no índice. */
    RepositorioDeAmostra comSpec(String nome, String conteudo) throws IOException {
        return com("docs/specs/" + nome, conteudo).comLinhaNoIndice(nome);
    }

    RepositorioDeAmostra comLinhaNoIndice(String nome) throws IOException {
        indice.append("| [%s](%s) | X |\n".formatted(nome, nome));
        return com(AcervoDeSpecs.INDICE.toString(), indice.toString());
    }

    static String cabecalho() {
        return CABECALHO;
    }

    AcervoDeSpecs acervo() throws IOException {
        return new RepositorioDeSpecs(raiz, new LeitorDeSpecs()).carregar();
    }

    /** Os achados de uma verificação, cada um na forma {@code CÓDIGO linha}. */
    List<String> achados(Verificacao verificacao) throws IOException {
        return verificacao.verificar(acervo()).stream()
                .map(achado -> achado.codigo().rotulo() + " " + achado.linha())
                .toList();
    }
}
