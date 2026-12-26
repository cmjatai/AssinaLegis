package br.leg.go.jatai.assinalegis;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.OkHttpClient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

/**
 * O {@link ApiService} com o {@code OkHttpClient} de verdade contra um servidor de mentira em
 * {@code 127.0.0.1}. As asserções são sobre a requisição como chegou no soquete.
 */
@Timeout(20)
class ApiServiceRedeTest {

    private static final String PREFS_NODE = "assinalegis_test_rede";
    private static final String TOKEN = "token-inventado-de-teste";
    private static final int PRAZO_SEGUNDOS = 5;

    /** Inclui zero, byte alto e CRLF, para acusar qualquer conversão no caminho. */
    private static final byte[] CONTEUDO = {'%', 'P', 'D', 'F', 0, (byte) 0xFF, '\r', '\n', (byte) 0x80, 'x'};

    private ServidorDeMentira servidor;
    private OkHttpClient client;

    @BeforeEach
    void setUp() throws IOException {
        servidor = new ServidorDeMentira();
        client = new OkHttpClient.Builder()
                .proxy(Proxy.NO_PROXY)
                .callTimeout(PRAZO_SEGUNDOS, TimeUnit.SECONDS)
                .build();
    }

    @AfterEach
    void tearDown() throws Exception {
        ApiService.clearInstanceForTest();
        ConfigService.clearInstanceForTest();
        client.dispatcher().executorService().shutdown();
        client.connectionPool().evictAll();
        servidor.close();
        Preferences.userRoot().node(PREFS_NODE).clear();
    }

    @AfterAll
    static void tearDownAll() throws Exception {
        Preferences prefs = Preferences.userRoot().node(PREFS_NODE);
        prefs.removeNode();
        Preferences.userRoot().flush();
    }

    private ApiService configurar(int porta, String token) {
        Preferences prefs = Preferences.userRoot().node(PREFS_NODE);
        prefs.put("url", "http://127.0.0.1:" + porta);
        if (token != null) prefs.put("token", token);

        ConfigService.resetForTest(prefs);
        ApiService.resetForTest(ConfigService.getInstance(), client);
        return ApiService.getInstance();
    }

    @Test
    @Tag("API-CON-015")
    void getComRespostaDeSucessoDevolveOCorpo() throws Exception {
        servidor.responder(200, CONTEUDO);
        ApiService api = configurar(servidor.porta(), TOKEN);

        try (InputStream resposta = api.get("materia", "proposicao", 7, null, null)) {
            assertArrayEquals(CONTEUDO, resposta.readAllBytes());
        }

        Requisicao requisicao = servidor.requisicao();
        assertEquals("GET", requisicao.metodo());
        assertEquals("/api/materia/proposicao/7/", requisicao.caminho());
    }

    @Test
    @Tag("API-CON-008")
    void comTokenGravadoOCabecalhoDeAutenticacaoChega() throws Exception {
        ApiService api = configurar(servidor.porta(), TOKEN);

        api.get("materia", "proposicao", null, null, null).close();

        assertEquals("Token " + TOKEN, servidor.requisicao().cabecalho("Authorization"));
    }

    @Test
    @Tag("API-CON-008")
    void semTokenGravadoOCabecalhoDeAutenticacaoNaoVai() throws Exception {
        ApiService api = configurar(servidor.porta(), null);

        api.get("materia", "proposicao", null, null, null).close();

        assertNull(servidor.requisicao().cabecalho("Authorization"));
    }

    @Test
    @Tag("API-CON-009")
    void postSemArquivoChegaEmJson() throws Exception {
        ApiService api = configurar(servidor.porta(), TOKEN);
        Map<String, Object> formulario = Map.of("descricao", "Indicação nº 1", "ano", 2026);

        api.post("materia", "proposicao", null, null, formulario, null).close();

        Requisicao requisicao = servidor.requisicao();
        assertEquals("POST", requisicao.metodo());
        assertEquals("/api/materia/proposicao/", requisicao.caminho());
        assertEquals("application/json; charset=utf-8", requisicao.cabecalho("Content-Type"));
        assertEquals(formulario, new ObjectMapper().readValue(requisicao.corpo(), Map.class));
    }

    @Test
    @Tag("API-CON-010")
    @Tag("API-CON-011")
    void patchComFileChegaEmMultipartComNomeEBytes(@TempDir Path pasta) throws Exception {
        File arquivo = Files.write(pasta.resolve("assinado.pdf"), CONTEUDO).toFile();
        ApiService api = configurar(servidor.porta(), TOKEN);

        api.patch("materia", "proposicao", 7, null, Map.of("texto_original", arquivo), null).close();

        Requisicao requisicao = servidor.requisicao();
        assertEquals("PATCH", requisicao.metodo());
        assertEquals("/api/materia/proposicao/7/", requisicao.caminho());
        Parte parte = parteUnica(requisicao);
        assertTrue(parte.cabecalhos().contains(
                        "Content-Disposition: form-data; name=\"texto_original\"; filename=\"assinado.pdf\""),
                parte.cabecalhos());
        assertArrayEquals(CONTEUDO, parte.conteudo());
    }

    @Test
    @Tag("API-CON-010")
    @Tag("API-CON-011")
    void patchComFileDataLevaNomeTipoEBytesInformados() throws Exception {
        ApiService api = configurar(servidor.porta(), TOKEN);
        ApiService.FileData arquivo = new ApiService.FileData("oficio.pdf", CONTEUDO, "application/pdf");

        api.patch("materia", "proposicao", 7, null, Map.of("texto_original", arquivo), null).close();

        Parte parte = parteUnica(servidor.requisicao());
        assertTrue(parte.cabecalhos().contains(
                        "Content-Disposition: form-data; name=\"texto_original\"; filename=\"oficio.pdf\""),
                parte.cabecalhos());
        assertTrue(parte.cabecalhos().contains("Content-Type: application/pdf"), parte.cabecalhos());
        assertArrayEquals(CONTEUDO, parte.conteudo());
    }

    @Test
    @Tag("API-CON-016")
    void resposta404ViraExcecaoComOCodigo() {
        verificarRespostaDeErro(404, "nao encontrado");
    }

    @Test
    @Tag("API-CON-016")
    void resposta500ViraExcecaoComOCodigo() {
        verificarRespostaDeErro(500, "erro interno");
    }

    @Test
    @Tag("API-CON-017")
    void servidorFechadoViraExcecaoDeRede() throws Exception {
        int porta = servidor.porta();
        servidor.close();
        ApiService api = configurar(porta, TOKEN);

        assertThrows(ConnectException.class, () -> api.get("materia", "proposicao", null, null, null));
    }

    private void verificarRespostaDeErro(int status, String corpo) {
        servidor.responder(status, corpo.getBytes(StandardCharsets.UTF_8));
        ApiService api = configurar(servidor.porta(), TOKEN);

        RuntimeException erro = assertThrows(RuntimeException.class,
                () -> api.get("materia", "proposicao", 7, null, null));

        assertEquals("API Error: " + status + " - " + corpo, erro.getMessage());
    }

    /** Extrai a única parte de um corpo multipart; ISO-8859-1 preserva os bytes um a um. */
    private static Parte parteUnica(Requisicao requisicao) {
        String tipo = requisicao.cabecalho("Content-Type");
        assertTrue(tipo.startsWith("multipart/form-data; boundary="), tipo);
        String limite = "--" + tipo.substring(tipo.indexOf('=') + 1);

        String corpo = new String(requisicao.corpo(), StandardCharsets.ISO_8859_1);
        String inicio = limite + "\r\n";
        String fim = "\r\n" + limite + "--\r\n";
        assertTrue(corpo.startsWith(inicio) && corpo.endsWith(fim), "delimitadores do multipart");

        String parte = corpo.substring(inicio.length(), corpo.length() - fim.length());
        assertFalse(parte.contains(limite), "o corpo deve ter uma parte só");
        int separador = parte.indexOf("\r\n\r\n");
        assertTrue(separador > 0, "a parte deve ter cabeçalhos e conteúdo");
        return new Parte(parte.substring(0, separador),
                parte.substring(separador + 4).getBytes(StandardCharsets.ISO_8859_1));
    }

    private record Parte(String cabecalhos, byte[] conteudo) {
    }

    private record Requisicao(String metodo, String caminho, Map<String, String> cabecalhos, byte[] corpo) {
        String cabecalho(String nome) {
            return cabecalhos.get(nome);
        }
    }

    /** Servidor HTTP mínimo: uma conexão por vez, uma requisição por conexão. */
    private static final class ServidorDeMentira implements AutoCloseable {

        private final ServerSocket soquete;
        private final Thread thread;
        private final BlockingQueue<Requisicao> recebidas = new LinkedBlockingQueue<>();
        private volatile int status = 200;
        private volatile byte[] resposta = new byte[0];

        ServidorDeMentira() throws IOException {
            soquete = new ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"));
            thread = new Thread(this::atender, "servidor-de-mentira");
            thread.setDaemon(true);
            thread.start();
        }

        int porta() {
            return soquete.getLocalPort();
        }

        void responder(int status, byte[] resposta) {
            this.status = status;
            this.resposta = resposta;
        }

        Requisicao requisicao() throws InterruptedException {
            Requisicao requisicao = recebidas.poll(PRAZO_SEGUNDOS, TimeUnit.SECONDS);
            assertNotNull(requisicao, "a requisição deve chegar ao servidor");
            return requisicao;
        }

        private void atender() {
            while (!soquete.isClosed()) {
                try (Socket conexao = soquete.accept()) {
                    conexao.setSoTimeout(PRAZO_SEGUNDOS * 1000);
                    recebidas.add(ler(new BufferedInputStream(conexao.getInputStream())));
                    escrever(conexao.getOutputStream());
                } catch (IOException e) {
                    // Soquete fechado no fim do teste ou conexão interrompida: o teste acusa pela falta da requisição.
                }
            }
        }

        private static Requisicao ler(InputStream entrada) throws IOException {
            String[] linhaInicial = lerLinha(entrada).split(" ");
            Map<String, String> cabecalhos = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            for (String linha = lerLinha(entrada); !linha.isEmpty(); linha = lerLinha(entrada)) {
                int doisPontos = linha.indexOf(':');
                cabecalhos.put(linha.substring(0, doisPontos), linha.substring(doisPontos + 1).trim());
            }

            byte[] corpo;
            if ("chunked".equals(cabecalhos.getOrDefault("Transfer-Encoding", "").toLowerCase(Locale.ROOT))) {
                corpo = lerEmBlocos(entrada);
            } else {
                corpo = lerBytes(entrada, Integer.parseInt(cabecalhos.getOrDefault("Content-Length", "0")));
            }
            return new Requisicao(linhaInicial[0], linhaInicial[1], cabecalhos, corpo);
        }

        private static byte[] lerEmBlocos(InputStream entrada) throws IOException {
            ByteArrayOutputStream corpo = new ByteArrayOutputStream();
            int tamanho;
            while ((tamanho = Integer.parseInt(lerLinha(entrada).split(";")[0].trim(), 16)) > 0) {
                corpo.write(lerBytes(entrada, tamanho));
                lerLinha(entrada);
            }
            while (!lerLinha(entrada).isEmpty()) {
                // Descarta os trailers.
            }
            return corpo.toByteArray();
        }

        private static byte[] lerBytes(InputStream entrada, int tamanho) throws IOException {
            byte[] bytes = entrada.readNBytes(tamanho);
            if (bytes.length < tamanho) throw new EOFException();
            return bytes;
        }

        private static String lerLinha(InputStream entrada) throws IOException {
            ByteArrayOutputStream linha = new ByteArrayOutputStream();
            for (int b = entrada.read(); b != '\n'; b = entrada.read()) {
                if (b < 0) throw new EOFException();
                if (b != '\r') linha.write(b);
            }
            return linha.toString(StandardCharsets.ISO_8859_1);
        }

        private void escrever(OutputStream saida) throws IOException {
            byte[] corpo = resposta;
            String cabecalhos = "HTTP/1.1 " + status + " Resposta\r\n"
                    + "Content-Length: " + corpo.length + "\r\n"
                    + "Connection: close\r\n\r\n";
            saida.write(cabecalhos.getBytes(StandardCharsets.ISO_8859_1));
            saida.write(corpo);
            saida.flush();
        }

        @Override
        public void close() throws IOException, InterruptedException {
            soquete.close();
            thread.join(TimeUnit.SECONDS.toMillis(PRAZO_SEGUNDOS));
            assertFalse(thread.isAlive(), "a thread do servidor deve terminar");
        }
    }
}
