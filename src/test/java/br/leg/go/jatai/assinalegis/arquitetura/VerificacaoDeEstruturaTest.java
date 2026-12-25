package br.leg.go.jatai.assinalegis.arquitetura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.module.ModuleDescriptor;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static br.leg.go.jatai.assinalegis.arquitetura.Amostra.R;
import static br.leg.go.jatai.assinalegis.arquitetura.Amostra.achados;
import static br.leg.go.jatai.assinalegis.arquitetura.Amostra.fonte;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Regras de estrutura, de classes compiladas, de FXML e de módulo")
class VerificacaoDeEstruturaTest {

    private static final String RAIZ = NomeDeClasse.RAIZ;

    @TempDir
    Path pasta;

    private String classe(String pacote, String declaracao) {
        return "package " + R + pacote + ";\n" + declaracao;
    }

    private Projeto compilado(String... fontes) throws IOException {
        return Projeto.vazio().comTipos(new CompiladorDeAmostra(pasta).tipos(fontes));
    }

    @Test
    void r01Pacotes() throws IOException {
        Projeto projeto = compilado(classe("util", "public class Fora {}"),
                classe("infra", "public class Solta {}"),
                classe("infra.pdf", "public class Carimbo {}"),
                "package " + RAIZ + ";\npublic class App {}");
        assertEquals(List.of("R1 " + R + "infra", "R1 " + R + "util"),
                achados(new VerificacaoR01Pacotes(), projeto).stream().sorted().toList());
    }

    @Test
    void r02RaizFechada() throws IOException {
        Projeto projeto = compilado("package " + RAIZ + ";\npublic class Ajuda {}",
                "package " + RAIZ + ";\npublic class Montagem { class Interna {} }",
                "package " + RAIZ + ";\npublic class App {}");
        assertEquals(List.of(R + "Ajuda"),
                new VerificacaoR02RaizFechada().verificar(projeto).stream().map(Violacao::classe).toList());
    }

    @Test
    void r05Portas() throws IOException {
        Projeto projeto = compilado(classe("aplicacao.porta", "public class Concreta {}"),
                classe("aplicacao.porta", "public interface Pdf { record Pagina() {} }"));
        assertEquals(List.of(R + "aplicacao.porta.Concreta"),
                new VerificacaoR05Portas().verificar(projeto).stream().map(Violacao::classe).toList());
    }

    @Test
    void r13Controladores() throws IOException {
        Projeto projeto = compilado(classe("ui", "public class Tela {}"), classe("dominio", "public class Doc {}"));
        var regra = new VerificacaoR13Controladores();
        String ui = R + "ui";
        assertEquals(List.of(), achados(regra, projeto.comTelas(new Tela("tela.fxml", ui, ui + ".Tela"))));
        for (Tela errada : List.of(new Tela("a.fxml", ui, ui + ".Sumida"),
                new Tela("b.fxml", R + "dominio", R + "dominio.Doc"),
                new Tela("c.fxml", RAIZ, ui + ".Tela"))) {
            assertEquals(List.of("R13 " + errada.controlador()), achados(regra, projeto.comTelas(errada)));
        }
    }

    @Test
    void r14Modulo() {
        var regra = new VerificacaoR14Modulo();
        Projeto projeto = Projeto.vazio().comTelas(new Tela("tela.fxml", R + "ui", R + "ui.Tela"));
        var conforme = ModuleDescriptor.newModule(RAIZ)
                .opens(Set.of(), R + "ui", Set.of("javafx.fxml")).exports(RAIZ).build();
        var errado = ModuleDescriptor.newModule(RAIZ)
                .opens(Set.of(), R + "ui", Set.of("outro.modulo")).exports(R + "dominio").build();
        assertEquals(List.of(), achados(regra, projeto.comModulo(conforme)));
        assertEquals(List.of("R14 " + R + "ui", "R14 " + R + "dominio"), achados(regra, projeto.comModulo(errado)));
    }

    @Test
    void r15CamposEstaticos() throws IOException {
        var regra = new VerificacaoR15CamposEstaticos();
        Projeto projeto = compilado(classe("aplicacao", """
                public class Unica {
                    static int contador;
                    static final Unica INSTANCIA = new Unica();
                    static class Guarda { static final Unica UNICA = new Unica(); }
                }"""));
        assertEquals(List.of("R15 campo INSTANCIA", "R15 campo UNICA", "R15 campo contador"),
                achados(regra, projeto).stream().sorted().toList());
    }

    @Test
    void r15Conforme() throws IOException {
        Projeto projeto = compilado(
                classe("dominio", "public class Zero { static final Zero ZERO = new Zero(); }"),
                classe("ui", "public enum Modo { A, B; static final Modo PADRAO = A; }"),
                classe("ui", """
                        public class Tela {
                            static final String TITULO = "x";
                            int escolher(Modo m) { return switch (m) { case A -> 1; case B -> 2; }; }
                        }"""));
        assertEquals(List.of(), achados(new VerificacaoR15CamposEstaticos(), projeto));
    }

    @Test
    void r16MetodosEstaticos() throws IOException {
        Projeto projeto = compilado(
                classe("infra.pdf", "public class Carimbo { static void desenhar() {} private static void x() {} }"),
                classe("ui", """
                        public enum Modo {
                            A;
                            static Modo de(String s) { return valueOf(s); }
                        }"""),
                classe("aplicacao", "public class Assinar { Runnable r = () -> {}; }"),
                classe("dominio", "public record Doc() { public static Doc vazio() { return new Doc(); } }"));
        assertEquals(List.of("R16 método de", "R16 método desenhar"),
                achados(new VerificacaoR16MetodosEstaticos(), projeto).stream().sorted().toList());
    }

    @Test
    void r20Falha() throws IOException {
        var regra = new VerificacaoR20Falha();
        Projeto aberta = compilado(classe("dominio", "public interface Falha {}"))
                .comFontes(fonte("ui.TextoDaFalha", "default -> \"erro\";"));
        assertEquals(List.of("R20 declaração", "R20 palavra default"), achados(regra, aberta));
        pasta = pasta.resolve("conforme");
        Projeto selada = compilado(classe("dominio", "public sealed interface Falha { record Rede() implements Falha {} }"))
                .comFontes(fonte("ui.TextoDaFalha", "case Falha.Rede r -> \"sem rede\";"));
        assertEquals(List.of(), achados(regra, selada));
    }

    @Test
    void r21Segredo() throws IOException {
        var regra = new VerificacaoR21Segredo();
        Projeto exposto = compilado(classe("dominio",
                "public record Segredo(String valor) {}"));
        // O record declara o toString que o compilador gera: quem o acusa é a condição de não ser record.
        assertEquals(List.of("R21 AutoCloseable", "R21 método valor", "R21 record"),
                achados(regra, exposto).stream().sorted().toList());
        pasta = pasta.resolve("conforme");
        Projeto guardado = compilado(classe("dominio", """
                public final class Segredo implements AutoCloseable {
                    public void close() {}
                    @Override public String toString() { return "***"; }
                    String interno() { return ""; }
                }"""));
        assertEquals(List.of(), achados(regra, guardado));
        pasta = pasta.resolve("semTexto");
        Projeto semToString = compilado(classe("dominio",
                "public final class Segredo implements AutoCloseable { public void close() {} }"));
        assertEquals(List.of("R21 toString"), achados(regra, semToString));
    }
}
