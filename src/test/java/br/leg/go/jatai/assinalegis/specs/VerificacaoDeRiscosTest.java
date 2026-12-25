package br.leg.go.jatai.assinalegis.specs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Verificação dos riscos")
class VerificacaoDeRiscosTest {

    private static final Ambiente BRANCH_LOCAL = new Ambiente("amostra-spec", false, "");
    private static final String BEM_ESCRITOS = """
            ## Riscos de segurança
            - AMO-STR-SEG-001 [Crítica] [observado] Risco.
              Decisão: D1.
            - AMO-STR-SEG-002 [Média] [observado] Risco.
            ## Dúvidas
            - D1. Pergunta.
            """;

    @TempDir
    Path raiz;

    private List<String> achados(String corpo, Ambiente ambiente) throws IOException {
        return new RepositorioDeAmostra(raiz).comSpec(corpo).achados(new VerificacaoDeRiscos(ambiente));
    }

    @Test
    @DisplayName("Risco bem escrito em branch do repositório interno não tem achado")
    void casoLimpo() throws IOException {
        assertEquals(List.of(), achados(BEM_ESCRITOS, BRANCH_LOCAL));
    }

    @Test
    @DisplayName("SPEC-SEG: risco no main, em PR para ele ou no CI")
    void riscoEmLugarPublico() throws IOException {
        List<String> esperado = List.of("SPEC-SEG 10", "SPEC-SEG 12");

        assertEquals(esperado, achados(BEM_ESCRITOS, new Ambiente("main", false, "")));
        assertEquals(esperado, achados(BEM_ESCRITOS, new Ambiente("amostra-spec", false, "main")));
        assertEquals(esperado, achados(BEM_ESCRITOS, new Ambiente("", true, "")));
    }

    @Test
    @DisplayName("SPEC-SEG: risco Crítico ou Alto sem dúvida, ou com dúvida que não existe")
    void riscoSemDuvida() throws IOException {
        assertEquals(List.of("SPEC-SEG 9", "SPEC-SEG 10"), achados("""
                - AMO-STR-SEG-001 [Crítica] [observado] Risco.
                - AMO-STR-SEG-002 [Alta] [observado] Risco. Decisão: D3.
                - AMO-STR-SEG-003 [Baixa] [observado] Risco.
                """, BRANCH_LOCAL));
    }

    @Test
    @DisplayName("A mensagem não traz o texto do risco")
    void mensagemSemOTextoDoRisco() throws IOException {
        AcervoDeSpecs acervo = new RepositorioDeAmostra(raiz)
                .comSpec("- AMO-STR-SEG-001 [Crítica] [observado] Segredo.\n").acervo();

        List<Achado> achados = new VerificacaoDeRiscos(new Ambiente("main", true, "")).verificar(acervo);

        assertEquals(2, achados.size());
        assertTrue(achados.stream().noneMatch(achado -> achado.toString().contains("Segredo")));
    }

    @Test
    @DisplayName("O ambiente vem do .git/HEAD e das variáveis do CI")
    void ambienteDoRepositorio() throws IOException {
        RepositorioDeAmostra repositorio = new RepositorioDeAmostra(raiz);
        assertEquals(new Ambiente("", false, ""), new FabricaDeAmbiente(raiz, Map.of()).criar());

        repositorio.com(".git/HEAD", "ref: refs/heads/main\n");
        assertEquals(new Ambiente("main", false, ""), new FabricaDeAmbiente(raiz, Map.of()).criar());

        repositorio.com(".git/HEAD", "0123456789abcdef\n");
        assertEquals(new Ambiente("", true, "main"),
                new FabricaDeAmbiente(raiz, Map.of("CI", "true", "GITHUB_BASE_REF", "main")).criar());
    }

    @Test
    @DisplayName("Numa worktree, o branch vem da pasta que o arquivo .git aponta")
    void ambienteDeWorktree() throws IOException {
        new RepositorioDeAmostra(raiz).com(".git", "gitdir: principal/worktrees/a\n")
                .com("principal/worktrees/a/HEAD", "ref: refs/heads/amostra-spec\n");

        assertEquals("amostra-spec", new FabricaDeAmbiente(raiz, Map.of()).criar().branch());
    }
}
