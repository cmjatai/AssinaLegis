package br.leg.go.jatai.assinalegis.specs;

import br.leg.go.jatai.assinalegis.specs.AcervoDeSpecs.LinhaDoIndice;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Repository: acha as specs em {@code docs/specs} e lê o índice do README delas. */
class RepositorioDeSpecs {

    private static final Pattern LINHA_COM_LINK = Pattern.compile("\\|\\s*\\[[^\\]]*\\]\\(([^)#]+)[^)]*\\).*");

    private final Path raiz;
    private final LeitorDeSpecs leitor;

    RepositorioDeSpecs(Path raiz, LeitorDeSpecs leitor) {
        this.raiz = raiz;
        this.leitor = leitor;
    }

    AcervoDeSpecs carregar() throws IOException {
        return new AcervoDeSpecs(raiz, lerSpecs(), lerIndice());
    }

    private List<Spec> lerSpecs() throws IOException {
        List<Path> arquivos;
        try (Stream<Path> caminhos = Files.walk(raiz.resolve(AcervoDeSpecs.INDICE).getParent())) {
            arquivos = caminhos.filter(Files::isRegularFile)
                    .filter(arquivo -> arquivo.toString().endsWith(".md"))
                    .filter(arquivo -> !arquivo.equals(raiz.resolve(AcervoDeSpecs.INDICE)))
                    .sorted()
                    .toList();
        }
        List<Spec> specs = new ArrayList<>();
        for (Path arquivo : arquivos) {
            specs.add(leitor.ler(raiz.relativize(arquivo), Files.readString(arquivo)));
        }
        return List.copyOf(specs);
    }

    private List<LinhaDoIndice> lerIndice() throws IOException {
        List<LinhaDoIndice> indice = new ArrayList<>();
        List<String> linhas = Files.readAllLines(raiz.resolve(AcervoDeSpecs.INDICE));
        boolean noIndice = false;
        for (int i = 0; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.startsWith("## ")) {
                noIndice = linha.strip().equals("## Índice");
            }
            Matcher link = LINHA_COM_LINK.matcher(linha);
            if (noIndice && link.matches()) {
                Path spec = AcervoDeSpecs.INDICE.resolveSibling(link.group(1).strip()).normalize();
                indice.add(new LinhaDoIndice(spec, i + 1));
            }
        }
        return List.copyOf(indice);
    }
}
