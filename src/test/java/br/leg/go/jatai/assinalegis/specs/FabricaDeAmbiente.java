package br.leg.go.jatai.assinalegis.specs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Factory: monta o {@link Ambiente} pelo {@code .git/HEAD} e pelas variáveis do GitHub Actions. */
class FabricaDeAmbiente {

    private static final String REFERENCIA_DE_BRANCH = "ref: refs/heads/";
    private static final String PONTEIRO_DE_WORKTREE = "gitdir: ";

    private final Path raiz;
    private final Map<String, String> variaveis;

    FabricaDeAmbiente(Path raiz, Map<String, String> variaveis) {
        this.raiz = raiz;
        this.variaveis = Map.copyOf(variaveis);
    }

    Ambiente criar() throws IOException {
        String ci = variaveis.getOrDefault("CI", "");
        return new Ambiente(branch(), !ci.isEmpty() && !ci.equals("false"),
                variaveis.getOrDefault("GITHUB_BASE_REF", ""));
    }

    /** Vazio fora de um repositório git e com o HEAD solto, como no checkout de PR do CI. */
    private String branch() throws IOException {
        Path git = raiz.resolve(".git");
        if (Files.isRegularFile(git)) {
            String ponteiro = Files.readString(git).strip();
            git = raiz.resolve(ponteiro.substring(PONTEIRO_DE_WORKTREE.length()));
        }
        Path head = git.resolve("HEAD");
        String conteudo = Files.exists(head) ? Files.readString(head).strip() : "";
        return conteudo.startsWith(REFERENCIA_DE_BRANCH) ? conteudo.substring(REFERENCIA_DE_BRANCH.length()) : "";
    }
}
