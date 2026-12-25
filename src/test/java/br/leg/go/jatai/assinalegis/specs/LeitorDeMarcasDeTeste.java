package br.leg.go.jatai.assinalegis.specs;

import org.junit.jupiter.api.Tag;

import java.io.IOException;
import java.lang.reflect.AnnotatedElement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Lê as marcas {@code @Tag} das classes de teste compiladas: da classe, das aninhadas e dos métodos.
 * As classes são carregadas sem inicializar. Marca fora do formato de ID é livre e não conta.
 */
class LeitorDeMarcasDeTeste {

    private static final Path FONTES = Path.of("src/test/java");

    private final Path raiz;
    private final Path compiladas;
    private final ClassLoader carregador;

    LeitorDeMarcasDeTeste(Path raiz, Path compiladas, ClassLoader carregador) {
        this.raiz = raiz;
        this.compiladas = compiladas;
        this.carregador = carregador;
    }

    List<MarcaDeTeste> ler() throws IOException {
        List<Path> arquivos;
        try (Stream<Path> caminhos = Files.walk(compiladas)) {
            arquivos = caminhos.filter(caminho -> caminho.toString().endsWith(".class")).sorted().toList();
        }
        List<MarcaDeTeste> marcas = new ArrayList<>();
        for (Path arquivo : arquivos) {
            String classe = compiladas.relativize(arquivo).toString()
                    .replaceFirst("\\.class$", "").replace('/', '.').replace('\\', '.');
            Path fonte = FONTES.resolve(classe.replaceFirst("\\$.*", "").replace('.', '/') + ".java");
            // Sem o fonte, a classe é sobra de uma compilação anterior, que só o clean apagaria.
            if (Files.exists(raiz.resolve(fonte))) {
                marcas.addAll(marcasDe(classe, fonte));
            }
        }
        return marcas.stream().distinct().toList();
    }

    private List<MarcaDeTeste> marcasDe(String nome, Path fonte) {
        try {
            Class<?> classe = Class.forName(nome, false, carregador);
            return Stream.<AnnotatedElement>concat(Stream.of(classe), Arrays.stream(classe.getDeclaredMethods()))
                    .flatMap(elemento -> Arrays.stream(elemento.getDeclaredAnnotationsByType(Tag.class)))
                    .map(marca -> IdDeRegra.de(marca.value().strip()))
                    .flatMap(Optional::stream)
                    .map(id -> new MarcaDeTeste(id, nome, fonte))
                    .toList();
        } catch (ClassNotFoundException | LinkageError erro) {
            throw new IllegalStateException("A classe de teste " + nome + " não carrega", erro);
        }
    }
}
