package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.spi.ToolProvider;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Compila fontes de amostra numa pasta temporária. */
class CompiladorDeAmostra {

    private final Path pasta;

    CompiladorDeAmostra(Path pasta) {
        this.pasta = pasta;
    }

    /** @param fontes o texto de cada arquivo, começando pela declaração {@code package} */
    Path compilar(String... fontes) {
        try {
            Path classes = Files.createDirectories(pasta.resolve("classes"));
            List<String> argumentos = new ArrayList<>(List.of("-d", classes.toString()));
            int indice = 0;
            for (String fonte : fontes) {
                Path destino = Files.createDirectories(pasta.resolve("fontes" + indice++));
                var declarado = java.util.regex.Pattern
                        .compile("\\b(?:class|interface|record|enum) (\\w+)").matcher(fonte);
                if (!declarado.find()) {
                    throw new IllegalArgumentException(fonte);
                }
                argumentos.add(Files.writeString(destino.resolve(declarado.group(1) + ".java"), fonte).toString());
            }
            int codigo = ToolProvider.findFirst("javac").orElseThrow()
                    .run(System.out, System.err, argumentos.toArray(String[]::new));
            if (codigo != 0) {
                throw new IllegalStateException("a amostra não compilou");
            }
            return classes;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    List<Class<?>> tipos(String... fontes) throws IOException {
        var leitor = new LeitorDoProjeto(null, ClassLoader.getPlatformClassLoader());
        return leitor.tipos(compilar(fontes));
    }
}
