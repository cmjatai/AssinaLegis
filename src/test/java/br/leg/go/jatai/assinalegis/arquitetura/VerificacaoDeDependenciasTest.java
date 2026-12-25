package br.leg.go.jatai.assinalegis.arquitetura;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static br.leg.go.jatai.assinalegis.arquitetura.Amostra.achados;
import static br.leg.go.jatai.assinalegis.arquitetura.Amostra.dependencia;
import static br.leg.go.jatai.assinalegis.arquitetura.Amostra.nome;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Regras de dependência")
class VerificacaoDeDependenciasTest {

    private void acusa(Verificacao regra, String codigo, String origem, String alvo) {
        assertEquals(List.of(codigo + " " + nome(alvo)), achados(regra, dependencia(origem, alvo)),
                origem + " -> " + alvo);
    }

    private void aceita(Verificacao regra, String origem, String alvo) {
        assertEquals(List.of(), achados(regra, dependencia(origem, alvo)), origem + " -> " + alvo);
    }

    @Test
    void r03Dominio() {
        var regra = new VerificacaoR03Dominio();
        acusa(regra, "R3", "dominio.Documento", "aplicacao.Assinar");
        aceita(regra, "dominio.Documento", "dominio.Falha");
        aceita(regra, "dominio.Documento", "java.util.List");
    }

    @Test
    void r04Aplicacao() {
        var regra = new VerificacaoR04Aplicacao();
        acusa(regra, "R4", "aplicacao.Assinar", "ui.Tela");
        acusa(regra, "R4", "aplicacao.porta.Servidor", "aplicacao.Assinar");
        aceita(regra, "aplicacao.Assinar", "aplicacao.porta.Servidor");
        aceita(regra, "aplicacao.porta.Servidor", "dominio.Documento");
    }

    @Test
    void r06Ui() {
        var regra = new VerificacaoR06Ui();
        acusa(regra, "R6", "ui.Tela", "aplicacao.porta.Servidor");
        aceita(regra, "ui.Tela", "aplicacao.Assinar");
    }

    @Test
    void r07Adaptador() {
        var regra = new VerificacaoR07Adaptador();
        acusa(regra, "R7", "infra.pdf.Carimbo", "infra.servidor.Cliente");
        acusa(regra, "R7", "infra.pdf.Carimbo", "MainController");
        aceita(regra, "infra.pdf.Carimbo", "infra.pdf.Desenho");
        aceita(regra, "infra.pdf.Carimbo", "AssinaturaService");
        aceita(regra, "infra.pdf.Carimbo", "aplicacao.porta.Pdf");
    }

    @Test
    void r08Raiz() {
        var regra = new VerificacaoR08Raiz();
        acusa(regra, "R8", "MainController", "infra.pdf.Carimbo");
        acusa(regra, "R8", "App", "aplicacao.porta.Pdf");
        acusa(regra, "R8", "MainController", "Montagem");
        aceita(regra, "Montagem", "infra.pdf.Carimbo");
        aceita(regra, "App", "Montagem");
        aceita(regra, "MainController", "aplicacao.Assinar");
    }

    @Test
    void r09Jdk() {
        var regra = new VerificacaoR09Jdk();
        acusa(regra, "R9", "dominio.Documento", "java.io.File");
        acusa(regra, "R9", "aplicacao.Assinar", "java.util.concurrent.Executor");
        acusa(regra, "R9", "aplicacao.porta.Pdf", "java.awt.Color");
        aceita(regra, "dominio.Documento", "java.lang.runtime.ObjectMethods");
        aceita(regra, "dominio.Documento", "java.time.format.DateTimeFormatter");
        aceita(regra, "aplicacao.porta.Pdf", "java.awt.image.BufferedImage");
        aceita(regra, "infra.arquivos.Disco", "java.io.File");
    }

    @Test
    void r10Javafx() {
        var regra = new VerificacaoR10Javafx();
        acusa(regra, "R10", "aplicacao.Assinar", "javafx.scene.Node");
        aceita(regra, "ui.Tela", "javafx.scene.Node");
        aceita(regra, "MainController", "javafx.scene.Node");
    }

    @Test
    void r11Bibliotecas() {
        var regra = new VerificacaoR11Bibliotecas();
        acusa(regra, "R11", "infra.pdf.Carimbo", "okhttp3.OkHttpClient");
        acusa(regra, "R11", "infra.pdf.Carimbo", "java.net.http.HttpClient");
        acusa(regra, "R11", "infra.servidor.Cliente", "org.apache.pdfbox.Loader");
        acusa(regra, "R11", "infra.pdf.Carimbo", "java.security.KeyStore");
        acusa(regra, "R11", "ui.Tela", "org.bouncycastle.cms.CMSSignedData");
        acusa(regra, "R11", "aplicacao.Assinar", "java.util.prefs.Preferences");
        acusa(regra, "R11", "ui.Tela", "com.fasterxml.jackson.databind.ObjectMapper");
        aceita(regra, "infra.servidor.Cliente", "okio.BufferedSink");
        aceita(regra, "infra.certificado.Token", "java.security.PrivateKey");
        aceita(regra, "infra.preferencias.Loja", "java.util.prefs.Preferences");
        aceita(regra, "infra.arquivos.Disco", "com.fasterxml.jackson.databind.ObjectMapper");
        aceita(regra, "ApiService", "okhttp3.OkHttpClient");
    }

    @Test
    void r12Fxml() {
        var regra = new VerificacaoR12Fxml();
        acusa(regra, "R12", "ui.Tela", "javafx.fxml.FXMLLoader");
        aceita(regra, "ui.CarregadorDeTela", "javafx.fxml.FXMLLoader");
        aceita(regra, "App", "javafx.fxml.FXMLLoader");
    }

    @Test
    void r17Threads() {
        var regra = new VerificacaoR17Threads();
        acusa(regra, "R17", "ui.Tela", "java.lang.Thread");
        acusa(regra, "R17", "infra.servidor.Cliente", "java.util.concurrent.Executors");
        aceita(regra, "Montagem", "java.util.concurrent.ForkJoinPool");
        aceita(regra, "MainController", "java.lang.Thread");
        aceita(regra, "ui.Execucao", "java.util.concurrent.Executor");
    }

    @Test
    void r18Execucao() {
        var regra = new VerificacaoR18Execucao();
        acusa(regra, "R18", "ui.Tela", "javafx.application.Platform");
        acusa(regra, "R18", "ui.Tela", "javafx.concurrent.Task");
        aceita(regra, "ui.Execucao", "javafx.concurrent.Task");
        aceita(regra, "App", "javafx.application.Platform");
    }

    @Test
    void r19FaltaDeMemoria() {
        var regra = new VerificacaoR19FaltaDeMemoria();
        acusa(regra, "R19", "ui.Tela", "java.lang.OutOfMemoryError");
        aceita(regra, "aplicacao.Tentativa", "java.lang.OutOfMemoryError");
    }

    @Test
    void r22CampoDeSegredo() {
        var regra = new VerificacaoR22CampoDeSegredo();
        acusa(regra, "R22", "ui.Tela", "javafx.scene.control.PasswordField");
        aceita(regra, "ui.CampoDeSegredo", "javafx.scene.control.PasswordField");
        aceita(regra, "ConfigController", "javafx.scene.control.PasswordField");
        assertEquals(List.of("R22 getText("), achados(regra, Projeto.vazio()
                .comFontes(Amostra.fonte("ui.CampoDeSegredo", "var s = campo.getText();"))));
        assertEquals(List.of(), achados(regra, Projeto.vazio()
                .comFontes(Amostra.fonte("ui.CampoDeSegredo", "var s = campo.getCharacters();"))));
    }

    @Test
    void r23Log() {
        var regra = new VerificacaoR23Log();
        acusa(regra, "R23", "aplicacao.Assinar", "java.util.logging.Logger");
        aceita(regra, "infra.arquivos.Registro", "java.util.logging.Logger");
        aceita(regra, "Montagem", "java.util.logging.Logger");
    }
}
