package br.leg.go.jatai.assinalegis.specs;

import br.leg.go.jatai.assinalegis.specs.Cabecalho.Campo;
import br.leg.go.jatai.assinalegis.specs.Evidencia.EvidenciaDeLinha;
import br.leg.go.jatai.assinalegis.specs.Evidencia.EvidenciaDeSimbolo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Leitor de specs")
class LeitorDeSpecsTest {

    private Spec ler(String conteudo) {
        return new LeitorDeSpecs().ler(RepositorioDeAmostra.SPEC, conteudo);
    }

    @Test
    @DisplayName("Campo do cabeçalho continua nas linhas seguintes")
    void campoDoCabecalhoComContinuacao() {
        Cabecalho cabecalho = ler("""
                # Amostra: spec

                Testes: `src/A.java`,
                `src/B.java`
                Quando ler: Antes de algo.
                """).cabecalho();

        assertEquals(List.of(Path.of("src/A.java"), Path.of("src/B.java")), cabecalho.caminhos(Campo.TESTES));
        assertEquals(5, cabecalho.valor(Campo.QUANDO_LER).orElseThrow().linha());
        assertTrue(cabecalho.valor(Campo.STATUS).isEmpty());
    }

    @Test
    @DisplayName("Caminho a criar não conta no cabeçalho")
    void caminhoACriarNaoConta() {
        Cabecalho cabecalho = ler("Código principal: `pom.xml`; `ci.yml` e `CHANGELOG.md` a criar\n").cabecalho();

        assertEquals(List.of(Path.of("pom.xml")), cabecalho.caminhos(Campo.CODIGO_PRINCIPAL));
    }

    @Test
    @DisplayName("A regra junta as linhas indentadas e lê as evidências")
    void regraComLinhasIndentadas() {
        Spec spec = ler("""
                ## Regras
                - AMO-STR-001 [implementado] Uma regra que cita `outro.xml:9`. Evidência: `pom.xml:3`,
                  `pom.xml:5-8`, `src/main/java/x/A.java::A.B.c`.
                Texto solto, com `pom.xml:99`.
                """);

        Regra regra = spec.regras().get(0);
        assertEquals(2, regra.linha());
        assertEquals(Optional.of(Marcador.IMPLEMENTADO), regra.marcador());
        assertEquals(List.of(
                new EvidenciaDeLinha(Path.of("pom.xml"), 3, 3),
                new EvidenciaDeLinha(Path.of("pom.xml"), 5, 8),
                new EvidenciaDeSimbolo(Path.of("src/main/java/x/A.java"), "A.B.c")), regra.evidencias());
        assertFalse(regra.evidenciaACriar());
    }

    @Test
    @DisplayName("Evidência a criar é reconhecida mesmo quebrada em duas linhas")
    void evidenciaACriarQuebrada() {
        Regra regra = ler("- AMO-STR-001 [acordado] Regra. Evidência: a\n  criar.\n").regras().get(0);

        assertTrue(regra.evidenciaACriar());
        assertTrue(regra.evidencias().isEmpty());
    }

    @Test
    @DisplayName("Regra em tabela é lida, com a evidência na célula")
    void regraEmTabela() {
        List<Regra> regras = ler("""
                | Regra | O quê | Evidência |
                | --- | --- | --- |
                | AMO-STR-001 [observado] | Uma regra | `pom.xml:2` |
                | AMO-STR-002 [desejado] | Outra regra | a criar |
                """).regras();

        assertEquals(1, regras.get(0).evidencias().size());
        assertTrue(regras.get(1).evidenciaACriar());
    }

    @Test
    @DisplayName("Bloco de código não define regra nem muda a numeração")
    void blocoDeCodigoNaoConta() {
        List<Regra> regras = ler("""
                ```markdown
                - AMO-STR-001 [observado] Exemplo.
                ```
                - AMO-STR-002 [observado] Regra.
                """).regras();

        assertEquals(List.of("AMO-STR-002"), regras.stream().map(Regra::idEscrito).toList());
        assertEquals(4, regras.get(0).linha());
    }

    @Test
    @DisplayName("Risco vai para os riscos, com severidade e marcador")
    void riscoComSeveridade() {
        Spec spec = ler("- AMO-STR-SEG-001 [Alta] [confirmado] Risco. Evidência: `pom.xml:1`. Decisão: D2.\n");

        assertTrue(spec.regras().isEmpty());
        Regra risco = spec.riscos().get(0);
        assertEquals(Optional.of(Severidade.ALTA), risco.severidade());
        assertEquals(Optional.of(Marcador.CONFIRMADO), risco.marcador());
        assertEquals(new IdDeRegra("AMO-STR", true, "001"), risco.id().orElseThrow());
    }

    @Test
    @DisplayName("Dúvidas só na seção delas, com ou sem a marca de fluxo")
    void duvidas() {
        Spec spec = ler("""
                ## Regras
                - D9. Não é dúvida.
                ## Dúvidas
                - D1. Uma.
                - D2 [fluxo]. Outra.
                - AMO-STR-001 é citada aqui, e não definida.
                """);

        assertEquals(List.of(new Duvida(1, 4), new Duvida(2, 5)), spec.duvidas());
        assertTrue(spec.regras().isEmpty());
    }
}
