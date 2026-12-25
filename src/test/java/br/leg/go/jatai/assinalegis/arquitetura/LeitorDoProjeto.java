package br.leg.go.jatai.assinalegis.arquitetura;

import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Builder do {@link Projeto} a partir das pastas de classes, de fontes e de recursos. */
class LeitorDoProjeto {

    private static final Pattern COMENTARIO_XML = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
    private static final Pattern CONTROLADOR = Pattern.compile("fx:controller\\s*=\\s*[\"']([^\"']+)[\"']");

    private final LeitorDeDependencias dependencias;
    private final ClassLoader pai;

    LeitorDoProjeto(LeitorDeDependencias dependencias, ClassLoader pai) {
        this.dependencias = dependencias;
        this.pai = pai;
    }

    Projeto ler(Path classes, Path fontes, Path recursos) throws IOException {
        return new Projeto(tipos(classes), dependencias.ler(classes.resolve("br")), fontes(fontes),
                telas(recursos), modulo(classes.resolve("module-info.class")));
    }

    List<Class<?>> tipos(Path classes) throws IOException {
        // O carregador fica aberto: a reflexão das regras ainda pede classes a ele.
        ClassLoader carregador = new URLClassLoader(new URL[] {classes.toUri().toURL()}, pai);
        List<Class<?>> tipos = new ArrayList<>();
        for (Path arquivo : arquivos(classes.resolve("br"), ".class")) {
            try {
                tipos.add(Class.forName(nome(classes, arquivo, ".class"), false, carregador));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        return tipos;
    }

    List<Fonte> fontes(Path raiz) throws IOException {
        List<Fonte> fontes = new ArrayList<>();
        for (Path arquivo : arquivos(raiz, ".java")) {
            if (!arquivo.endsWith("module-info.java")) {
                fontes.add(new Fonte(new NomeDeClasse(nome(raiz, arquivo, ".java")), Files.readAllLines(arquivo)));
            }
        }
        return fontes;
    }

    List<Tela> telas(Path recursos) throws IOException {
        List<Tela> telas = new ArrayList<>();
        for (Path arquivo : arquivos(recursos, ".fxml")) {
            Path pasta = recursos.relativize(arquivo).getParent();
            String pacote = pasta == null ? "" : pasta.toString().replace(arquivo.getFileSystem().getSeparator(), ".");
            String texto = COMENTARIO_XML.matcher(Files.readString(arquivo)).replaceAll("");
            var achado = CONTROLADOR.matcher(texto);
            while (achado.find()) {
                telas.add(new Tela(recursos.relativize(arquivo).toString(), pacote, achado.group(1)));
            }
        }
        return telas;
    }

    private ModuleDescriptor modulo(Path arquivo) throws IOException {
        try (InputStream entrada = Files.newInputStream(arquivo)) {
            return ModuleDescriptor.read(entrada);
        }
    }

    private List<Path> arquivos(Path raiz, String extensao) throws IOException {
        try (Stream<Path> caminhos = Files.walk(raiz)) {
            return caminhos.filter(c -> c.toString().endsWith(extensao)).sorted().toList();
        }
    }

    private String nome(Path raiz, Path arquivo, String extensao) {
        String relativo = raiz.relativize(arquivo).toString();
        return relativo.substring(0, relativo.length() - extensao.length())
                .replace(arquivo.getFileSystem().getSeparator(), ".");
    }
}
