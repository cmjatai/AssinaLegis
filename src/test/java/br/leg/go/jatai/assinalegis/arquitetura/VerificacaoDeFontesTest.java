package br.leg.go.jatai.assinalegis.arquitetura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static br.leg.go.jatai.assinalegis.arquitetura.Amostra.achados;
import static br.leg.go.jatai.assinalegis.arquitetura.Amostra.fonte;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Regras de fonte")
class VerificacaoDeFontesTest {

    private int violacoes(Verificacao regra, String classe, String... linhas) {
        return achados(regra, Projeto.vazio().comFontes(fonte(classe, linhas))).size();
    }

    @Test
    void r24Capturas() {
        var regra = new VerificacaoR24Capturas();
        for (String linha : List.of("e.printStackTrace();", "System.out.println();", "System.err.println();",
                "} catch (Exception e) {", "} catch(final Throwable t) {", "// System.out",
                "} catch (RuntimeException e) {")) {
            assertEquals(1, violacoes(regra, "ui.Tela", linha), linha);
        }
        assertEquals(0, violacoes(regra, "ui.Tela", "} catch (IOException e) {"));
        assertEquals(0, violacoes(regra, "aplicacao.Tentativa", "} catch (RuntimeException e) {"));
        assertEquals(1, violacoes(regra, "aplicacao.Tentativa", "} catch (Exception e) {"));
        assertEquals(0, violacoes(regra, "MainController", "e.printStackTrace();"));
    }

    @Test
    void r25Mensagens() {
        var regra = new VerificacaoR25Mensagens();
        assertEquals(1, violacoes(regra, "ui.Tela", "mostrar(e.getMessage());"));
        assertEquals(1, violacoes(regra, "ui.Tela", "mostrar(e.getLocalizedMessage());"));
        assertEquals(0, violacoes(regra, "ui.Tela", "mostrar(texto.de(falha));"));
        assertEquals(0, violacoes(regra, "infra.pdf.Carimbo", "e.getMessage();"));
    }

    @Test
    void r26TetoDoLegado() {
        var regra = new VerificacaoR26TetoDoLegado(Map.of("App", Map.of(MedidaDoLegado.THREAD, 1)));
        assertEquals(0, violacoes(regra, "App", "new Thread(a).start(); new Thread(b).start();"));
        assertEquals(List.of("R26 THREAD em 2 linha(s)"),
                achados(regra, Projeto.vazio().comFontes(fonte("App", "new Thread(a);", "new Thread(b);"))));
        assertEquals(List.of("R26 THREAD em 0 linha(s)"),
                achados(regra, Projeto.vazio().comFontes(fonte("App", "executor.execute(a);"))));
        assertEquals(List.of("R26 CONSOLE em 1 linha(s)"), achados(regra, Projeto.vazio()
                .comFontes(fonte("App", "new Thread(a);"), fonte("TokenService", "System.err.println();"))));
    }
}
