package br.leg.go.jatai.assinalegis.specs;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Procura citações de ID nos arquivos de texto do repositório. As abreviações {@code PREFIXO-003, 004 e
 * 010} e {@code PREFIXO-003 a 006} contam com o prefixo do ID completo. Num intervalo, só as pontas.
 */
class LeitorDeReferencias {

    private static final String NUMERO_ABREVIADO = "\\d{3}(?!\\w|[.,-]\\d)";
    private static final Pattern CITACAO = Pattern.compile(
            "(?<![\\w-])" + IdDeRegra.EXPRESSAO + "(?!\\w)((?:(?:,\\s*(?:e\\s+)?|\\s+[ea]\\s+)" + NUMERO_ABREVIADO + ")*)");
    private static final Pattern ABREVIADO = Pattern.compile(NUMERO_ABREVIADO);

    private final Path raiz;
    private final List<Path> origens;

    /** @param origens arquivos e pastas onde procurar, relativos à raiz; os que não existem são pulados */
    LeitorDeReferencias(Path raiz, List<Path> origens) {
        this.raiz = raiz;
        this.origens = List.copyOf(origens);
    }

    List<Referencia> ler() throws IOException {
        List<Referencia> referencias = new ArrayList<>();
        for (Path origem : origens) {
            if (!Files.exists(raiz.resolve(origem))) {
                continue;
            }
            List<Path> arquivos;
            try (Stream<Path> caminhos = Files.walk(raiz.resolve(origem))) {
                arquivos = caminhos.filter(Files::isRegularFile).sorted().toList();
            }
            for (Path arquivo : arquivos) {
                referencias.addAll(citacoes(raiz.relativize(arquivo), textoDe(arquivo)));
            }
        }
        return List.copyOf(referencias);
    }

    /** O texto do arquivo, ou vazio se ele não é texto em UTF-8, como os ícones. */
    private String textoDe(Path arquivo) throws IOException {
        try {
            return Files.readString(arquivo);
        } catch (CharacterCodingException binario) {
            return "";
        }
    }

    private List<Referencia> citacoes(Path arquivo, String texto) {
        List<Referencia> referencias = new ArrayList<>();
        Matcher citacao = CITACAO.matcher(texto);
        while (citacao.find()) {
            IdDeRegra id = IdDeRegra.de(citacao.group(1), citacao.group(2));
            referencias.add(new Referencia(id, arquivo, linhaDe(texto, citacao.start())));
            Matcher abreviado = ABREVIADO.matcher(texto).region(citacao.start(3), citacao.end(3));
            abreviado.useTransparentBounds(true);
            while (abreviado.find()) {
                referencias.add(new Referencia(id.comNumero(abreviado.group()), arquivo,
                        linhaDe(texto, abreviado.start())));
            }
        }
        return referencias;
    }

    private int linhaDe(String texto, int posicao) {
        return 1 + (int) texto.substring(0, posicao).chars().filter(caractere -> caractere == '\n').count();
    }
}
