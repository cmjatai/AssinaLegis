package br.leg.go.jatai.assinalegis;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.apache.pdfbox.pdmodel.interactive.form.PDAcroForm;
import org.apache.pdfbox.pdmodel.interactive.form.PDSignatureField;
import org.bouncycastle.asn1.ASN1Encodable;
import org.bouncycastle.asn1.ASN1InputStream;
import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.asn1.ASN1OctetString;
import org.bouncycastle.asn1.cms.Attribute;
import org.bouncycastle.asn1.cms.AttributeTable;
import org.bouncycastle.asn1.cms.CMSAttributes;
import org.bouncycastle.asn1.cms.ContentInfo;
import org.bouncycastle.asn1.cms.Time;
import org.bouncycastle.asn1.nist.NISTObjectIdentifiers;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.cms.CMSException;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.junit.jupiter.api.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.security.cert.CertificateEncodingException;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Caracterização do PDF assinado: o que o arquivo entregue tem de ter, qualquer que seja a versão das
 * bibliotecas de PDF e de criptografia.
 *
 * A conferência é feita sobre o próprio arquivo: os bytes cobertos saem do {@code ByteRange} e o bloco CMS
 * sai do intervalo que ele deixa de fora. A cadeia de certificados (raiz, intermediária e assinante) é
 * gerada no teste.
 */
class AssinaturaCaracterizacaoTest {

    private static final String ALIAS_TESTE = "chave-teste";
    private static final char[] SEM_SENHA = new char[0];

    private static X509Certificate certAssinante;
    private static List<X509Certificate> cadeia;
    private static KeyStore keyStoreTeste;
    private static Preferences prefs;

    private final List<DocumentViewerController.DocumentItem> itensAssinados = new ArrayList<>();
    private AssinaturaService service;

    /** Uma assinatura lida do arquivo: os bytes que ela cobre, o bloco CMS e onde a cobertura termina. */
    private record Assinatura(byte[] conteudoCoberto, byte[] cms, int fimDaCobertura) {}

    @BeforeAll
    static void gerarCadeiaDeTeste() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair chavesRaiz = kpg.generateKeyPair();
        KeyPair chavesIntermediaria = kpg.generateKeyPair();
        KeyPair chavesAssinante = kpg.generateKeyPair();

        X500Name raiz = new X500Name("CN=Raiz Teste,O=Camara Test,C=BR");
        X500Name intermediaria = new X500Name("CN=Intermediaria Teste,O=Camara Test,C=BR");
        X500Name assinante = new X500Name("CN=Assinante Teste,O=Camara Test,C=BR");

        X509Certificate certRaiz = emitir(raiz, chavesRaiz, raiz, chavesRaiz, 1, true);
        X509Certificate certIntermediaria =
                emitir(intermediaria, chavesIntermediaria, raiz, chavesRaiz, 2, true);
        certAssinante = emitir(assinante, chavesAssinante, intermediaria, chavesIntermediaria, 3, false);
        cadeia = List.of(certAssinante, certIntermediaria, certRaiz);

        keyStoreTeste = KeyStore.getInstance("PKCS12");
        keyStoreTeste.load(null, null);
        keyStoreTeste.setKeyEntry(ALIAS_TESTE, chavesAssinante.getPrivate(), SEM_SENHA,
                cadeia.toArray(new Certificate[0]));

        prefs = Preferences.userRoot().node("assinalegis_test_caracterizacao");
    }

    private static X509Certificate emitir(X500Name titular, KeyPair chavesTitular, X500Name emissor,
                                          KeyPair chavesEmissor, long serie, boolean autoridade) throws Exception {
        Instant agora = Instant.now();
        JcaX509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                emissor,
                BigInteger.valueOf(serie),
                Date.from(agora.minus(Duration.ofDays(1))),
                Date.from(agora.plus(Duration.ofDays(365))),
                titular,
                chavesTitular.getPublic());
        builder.addExtension(Extension.basicConstraints, true, new BasicConstraints(autoridade));
        builder.addExtension(Extension.keyUsage, true, new KeyUsage(autoridade
                ? KeyUsage.keyCertSign | KeyUsage.cRLSign
                : KeyUsage.digitalSignature | KeyUsage.nonRepudiation));
        return new JcaX509CertificateConverter().getCertificate(
                builder.build(new JcaContentSignerBuilder("SHA256withRSA").build(chavesEmissor.getPrivate())));
    }

    @BeforeEach
    void setUp() {
        ConfigService.resetForTest(prefs);
        service = new AssinaturaService();
    }

    @AfterEach
    void tearDown() throws IOException, BackingStoreException {
        for (DocumentViewerController.DocumentItem item : itensAssinados) {
            if (item.getPdDocumentSigned() != null) {
                item.getPdDocumentSigned().close();
            }
        }
        prefs.clear();
        ConfigService.clearInstanceForTest();
    }

    @AfterAll
    static void removerNode() throws BackingStoreException {
        prefs.removeNode();
    }

    // -----------------------------------------------------------------------
    // Testes
    // -----------------------------------------------------------------------

    @Test
    void assinaturaConfereComOCertificado() throws Exception {
        byte[] assinado = assinar(pdfDeUmaPagina());

        Assinatura assinatura = unicaAssinatura(assinado);
        assertEquals(assinado.length, assinatura.fimDaCobertura(),
                "A cobertura da assinatura deve ir até o fim do arquivo");
        assertTrue(confere(assinatura, assinatura.conteudoCoberto()),
                "A assinatura deve conferir com o certificado do assinante");

        // Controle da própria conferência: um bit diferente no conteúdo coberto tem de ser acusado
        byte[] alterado = assinatura.conteudoCoberto().clone();
        alterado[alterado.length / 2] ^= 1;
        assertThrows(CMSException.class, () -> confere(assinatura, alterado));
    }

    @Test
    @Tag("ASS-PDF-018")
    void pdfAssinadoPreservaOsBytesDePartida() throws Exception {
        byte[] partida = pdfDeUmaPagina();
        byte[] copiaDaPartida = partida.clone();

        byte[] assinado = assinar(partida);

        assertComecaCom(assinado, copiaDaPartida);
    }

    @Test
    @Tag("ASS-PDF-012")
    @Tag("ASS-PDF-018")
    void segundaAssinaturaCriaOutroCampoEPreservaAPrimeira() throws Exception {
        byte[] primeiro = assinar(pdfDeUmaPagina());
        byte[] segundo = assinar(primeiro);

        assertComecaCom(segundo, primeiro);
        try (PDDocument doc = Loader.loadPDF(segundo)) {
            assertEquals(List.of("Signature1", "Signature2"), doc.getSignatureFields().stream()
                    .map(PDSignatureField::getPartialName)
                    .sorted()
                    .toList());
        }

        List<Assinatura> assinaturas = lerAssinaturas(segundo);
        assertEquals(2, assinaturas.size());
        Assinatura anterior = assinaturas.get(0);
        Assinatura nova = assinaturas.get(1);

        assertEquals(primeiro.length, anterior.fimDaCobertura(),
                "A primeira assinatura deve continuar cobrindo o primeiro arquivo inteiro");
        assertEquals(segundo.length, nova.fimDaCobertura(),
                "A segunda assinatura deve cobrir o segundo arquivo inteiro");
        assertTrue(confere(anterior, anterior.conteudoCoberto()), "A primeira assinatura deve continuar conferindo");
        assertTrue(confere(nova, nova.conteudoCoberto()), "A segunda assinatura deve conferir");
    }

    @Test
    @Tag("ASS-PDF-012")
    void campoDeAssinaturaVazioContinuaVazio() throws Exception {
        byte[] assinado = assinar(pdfComCampoDeAssinaturaVazio("reservado"));

        try (PDDocument doc = Loader.loadPDF(assinado)) {
            List<PDSignatureField> campos = doc.getSignatureFields();
            assertEquals(2, campos.size(), "A assinatura deve criar um campo próprio");
            PDSignatureField reservado = campos.stream()
                    .filter(campo -> "reservado".equals(campo.getPartialName()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("O campo que o PDF já trazia deve continuar lá"));
            assertNull(reservado.getSignature(), "O campo que o PDF já trazia deve continuar vazio");
        }
        assertEquals(1, lerAssinaturas(assinado).size());
    }

    @Test
    @Tag("ASS-PDF-013")
    void cmsEhDestacadoEUsaSha256ComRsa() throws Exception {
        Assinatura assinatura = unicaAssinatura(assinar(pdfDeUmaPagina()));

        CMSSignedData semConteudo = new CMSSignedData(contentInfo(assinatura.cms()));
        assertNull(semConteudo.getSignedContent(), "O CMS não deve levar o conteúdo assinado");

        SignerInformation signatario = unicoSignatario(semConteudo);
        assertEquals(NISTObjectIdentifiers.id_sha256.getId(), signatario.getDigestAlgOID());
        // As duas formas de identificar RSA com SHA-256 no SignerInfo são válidas
        Set<String> rsa = Set.of(PKCSObjectIdentifiers.rsaEncryption.getId(),
                PKCSObjectIdentifiers.sha256WithRSAEncryption.getId());
        assertTrue(rsa.contains(signatario.getEncryptionAlgOID()),
                "Algoritmo de assinatura inesperado: " + signatario.getEncryptionAlgOID());
    }

    @Test
    @Tag("ASS-PDF-015")
    void cmsLevaACadeiaInteiraDoAlias() throws Exception {
        Assinatura assinatura = unicaAssinatura(assinar(pdfDeUmaPagina()));

        CMSSignedData dados = new CMSSignedData(contentInfo(assinatura.cms()));
        List<String> noCms = new ArrayList<>();
        for (X509CertificateHolder certificado : dados.getCertificates().getMatches(null)) {
            noCms.add(HexFormat.of().formatHex(certificado.getEncoded()));
        }
        List<String> noAlias = new ArrayList<>();
        for (X509Certificate certificado : cadeia) {
            noAlias.add(HexFormat.of().formatHex(certificado.getEncoded()));
        }
        assertEquals(noAlias.stream().sorted().toList(), noCms.stream().sorted().toList(),
                "O CMS deve levar todos os certificados da cadeia, e só eles");

        assertTrue(unicoSignatario(dados).getSID().match(holder(certAssinante)),
                "O signatário deve ser o primeiro certificado da cadeia");
    }

    @Test
    @Tag("ASS-PDF-016")
    void cmsTrazOsAtributosAssinados() throws Exception {
        Instant antes = Instant.now();
        byte[] assinado = assinar(pdfDeUmaPagina());
        Instant depois = Instant.now();

        Assinatura assinatura = unicaAssinatura(assinado);
        AttributeTable atributos =
                unicoSignatario(new CMSSignedData(contentInfo(assinatura.cms()))).getSignedAttributes();
        assertNotNull(atributos, "A assinatura deve ter atributos assinados");

        assertEquals(PKCSObjectIdentifiers.data, valor(atributos, CMSAttributes.contentType));

        byte[] resumo = MessageDigest.getInstance("SHA-256").digest(assinatura.conteudoCoberto());
        assertArrayEquals(resumo,
                ASN1OctetString.getInstance(valor(atributos, CMSAttributes.messageDigest)).getOctets());

        // A hora vai no atributo com precisão de segundos
        Instant hora = Time.getInstance(valor(atributos, CMSAttributes.signingTime)).getDate().toInstant();
        assertFalse(hora.isBefore(antes.minusSeconds(1)), "Hora da assinatura anterior à assinatura: " + hora);
        assertFalse(hora.isAfter(depois.plusSeconds(1)), "Hora da assinatura posterior à assinatura: " + hora);

        assertNotNull(atributos.get(CMSAttributes.cmsAlgorithmProtect),
                "Falta o atributo de proteção de algoritmo");
    }

    // -----------------------------------------------------------------------
    // Apoio
    // -----------------------------------------------------------------------

    private byte[] assinar(byte[] partida) throws Exception {
        DocumentViewerController.DocumentItem item =
                new DocumentViewerController.DocumentItem("Documento Teste", "Descrição", null);
        item.setOriginalBytes(partida);
        itensAssinados.add(item);
        service.assinarDocumentos(List.of(item), keyStoreTeste, ALIAS_TESTE, SEM_SENHA);
        assertNotNull(item.getSignedBytes(), "A assinatura deve produzir o PDF assinado");
        return item.getSignedBytes();
    }

    private static byte[] pdfDeUmaPagina() throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage(PDRectangle.A4));
            doc.save(baos);
            return baos.toByteArray();
        }
    }

    private static byte[] pdfComCampoDeAssinaturaVazio(String nome) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDPage pagina = new PDPage(PDRectangle.A4);
            doc.addPage(pagina);
            PDAcroForm formulario = new PDAcroForm(doc);
            doc.getDocumentCatalog().setAcroForm(formulario);

            PDSignatureField campo = new PDSignatureField(formulario);
            campo.setPartialName(nome);
            PDAnnotationWidget widget = campo.getWidgets().get(0);
            widget.setRectangle(new PDRectangle(300, 700, 150, 50));
            widget.setPage(pagina);
            pagina.getAnnotations().add(widget);
            formulario.getFields().add(campo);

            doc.save(baos);
            return baos.toByteArray();
        }
    }

    private static void assertComecaCom(byte[] arquivo, byte[] partida) {
        assertTrue(arquivo.length > partida.length, "O arquivo assinado deve ser maior que o de partida");
        assertArrayEquals(partida, Arrays.copyOf(arquivo, partida.length),
                "Os bytes de partida devem ficar intactos no começo do arquivo assinado");
    }

    /** Lê as assinaturas do arquivo, da mais antiga para a mais nova. */
    private static List<Assinatura> lerAssinaturas(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return doc.getSignatureDictionaries().stream()
                    .map(assinatura -> ler(pdf, assinatura))
                    .sorted(Comparator.comparingInt(Assinatura::fimDaCobertura))
                    .toList();
        }
    }

    private static Assinatura unicaAssinatura(byte[] pdf) throws IOException {
        List<Assinatura> assinaturas = lerAssinaturas(pdf);
        assertEquals(1, assinaturas.size(), "O PDF assinado uma vez deve ter uma assinatura");
        return assinaturas.get(0);
    }

    private static Assinatura ler(byte[] pdf, PDSignature assinatura) {
        int[] faixa = assinatura.getByteRange();
        assertEquals(4, faixa.length, "O ByteRange deve ter dois trechos");
        assertEquals(0, faixa[0], "A cobertura deve começar no primeiro byte");
        int inicioDoBloco = faixa[1];
        int fimDoBloco = faixa[2];
        int fimDaCobertura = faixa[2] + faixa[3];

        // Fora da cobertura só pode ficar o próprio bloco CMS, escrito como <hexadecimal>
        assertEquals('<', (char) pdf[inicioDoBloco]);
        assertEquals('>', (char) pdf[fimDoBloco - 1]);
        byte[] cms = HexFormat.of().parseHex(new String(
                pdf, inicioDoBloco + 1, fimDoBloco - inicioDoBloco - 2, StandardCharsets.US_ASCII));

        ByteArrayOutputStream coberto = new ByteArrayOutputStream();
        coberto.write(pdf, 0, inicioDoBloco);
        coberto.write(pdf, fimDoBloco, fimDaCobertura - fimDoBloco);
        return new Assinatura(coberto.toByteArray(), cms, fimDaCobertura);
    }

    /** O bloco reservado no PDF é maior que o CMS: lê só a primeira estrutura ASN.1. */
    private static ContentInfo contentInfo(byte[] cms) throws IOException {
        try (ASN1InputStream entrada = new ASN1InputStream(cms)) {
            return ContentInfo.getInstance(entrada.readObject());
        }
    }

    private static boolean confere(Assinatura assinatura, byte[] conteudo) throws Exception {
        CMSSignedData dados = new CMSSignedData(
                new CMSProcessableByteArray(conteudo), contentInfo(assinatura.cms()));
        return unicoSignatario(dados).verify(new JcaSimpleSignerInfoVerifierBuilder().build(certAssinante));
    }

    private static SignerInformation unicoSignatario(CMSSignedData dados) {
        assertEquals(1, dados.getSignerInfos().size(), "O CMS deve ter um só signatário");
        return dados.getSignerInfos().getSigners().iterator().next();
    }

    private static ASN1Encodable valor(AttributeTable atributos, ASN1ObjectIdentifier tipo) {
        Attribute atributo = atributos.get(tipo);
        assertNotNull(atributo, "Falta o atributo assinado " + tipo);
        return atributo.getAttrValues().getObjectAt(0);
    }

    private static X509CertificateHolder holder(X509Certificate certificado)
            throws CertificateEncodingException, IOException {
        return new X509CertificateHolder(certificado.getEncoded());
    }
}
