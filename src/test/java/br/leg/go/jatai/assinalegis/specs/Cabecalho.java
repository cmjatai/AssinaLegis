package br.leg.go.jatai.assinalegis.specs;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Os campos entre o título da spec e a primeira seção. */
record Cabecalho(Map<Campo, Valor> valores) {

    enum Campo {
        STATUS("Status:"),
        ULTIMA_VERIFICACAO("Última verificação:"),
        CODIGO_PRINCIPAL("Código principal:"),
        TESTES("Testes:"),
        QUANDO_LER("Quando ler:");

        private final String rotulo;

        Campo(String rotulo) {
            this.rotulo = rotulo;
        }

        String rotulo() {
            return rotulo;
        }
    }

    /** O valor de um campo, numa linha só, e a linha em que ele começa. */
    record Valor(String texto, int linha) {}

    private static final Pattern ENTRE_CRASES = Pattern.compile("`([^`]+)`");
    private static final Pattern FORMA_DE_CAMINHO = Pattern.compile("[\\w./-]*[./][\\w./-]*");

    Optional<Valor> valor(Campo campo) {
        return Optional.ofNullable(valores.get(campo));
    }

    /**
     * Os caminhos entre crases do campo. Ficam de fora os que a spec declara "a criar": o trecho vai
     * até o ponto e vírgula, como em {@code `pom.xml`; `ci.yml` e `CHANGELOG.md` a criar}.
     */
    List<Path> caminhos(Campo campo) {
        return valor(campo).stream()
                .flatMap(valor -> Stream.of(valor.texto().split(";")))
                .filter(trecho -> !trecho.contains("a criar"))
                .flatMap(trecho -> ENTRE_CRASES.matcher(trecho).results())
                .map((MatchResult achado) -> achado.group(1))
                .filter(texto -> FORMA_DE_CAMINHO.matcher(texto).matches())
                .map(texto -> Path.of(texto).normalize())
                .toList();
    }
}
