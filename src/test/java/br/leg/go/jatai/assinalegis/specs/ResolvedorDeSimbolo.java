package br.leg.go.jatai.assinalegis.specs;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Confere o símbolo de uma evidência na classe compilada, por reflexão. A classe é carregada sem ser
 * inicializada: os controllers têm estado do JavaFX.
 */
class ResolvedorDeSimbolo {

    private static final List<Path> FONTES = List.of(Path.of("src/main/java"), Path.of("src/test/java"));

    private final ClassLoader carregador;

    ResolvedorDeSimbolo(ClassLoader carregador) {
        this.carregador = carregador;
    }

    /**
     * O que há de errado com o símbolo, ou vazio se ele existe.
     *
     * @param arquivo o arquivo {@code .java}, relativo à raiz
     * @param simbolo {@code Classe}, {@code Classe.membro} ou {@code Classe.Aninhada.membro}
     */
    Optional<String> problema(Path arquivo, String simbolo) {
        Optional<String> nome = nomeDaClasse(arquivo);
        if (nome.isEmpty()) {
            return Optional.of("arquivo Java fora de src/main/java e de src/test/java: " + arquivo);
        }
        try {
            return problemaNaClasse(Class.forName(nome.get(), false, carregador), simbolo);
        } catch (ClassNotFoundException | LinkageError erro) {
            return Optional.of("a classe " + nome.get() + " não carrega: " + erro);
        }
    }

    private Optional<String> nomeDaClasse(Path arquivo) {
        return FONTES.stream()
                .filter(arquivo::startsWith)
                .map(fonte -> fonte.relativize(arquivo).toString())
                .map(relativo -> relativo.replaceFirst("\\.java$", "").replace('/', '.').replace('\\', '.'))
                .findFirst();
    }

    private Optional<String> problemaNaClasse(Class<?> classe, String simbolo) {
        String[] segmentos = simbolo.split("\\.", -1);
        if (!segmentos[0].equals(classe.getSimpleName())) {
            return Optional.of("o símbolo " + simbolo + " não começa por " + classe.getSimpleName());
        }
        Class<?> atual = classe;
        for (int i = 1; i < segmentos.length; i++) {
            Optional<Class<?>> aninhado = tipoAninhado(atual, segmentos[i]);
            boolean ultimo = i == segmentos.length - 1;
            if (aninhado.isEmpty() && !(ultimo && temMembro(atual, segmentos[i]))) {
                return Optional.of(atual.getSimpleName() + " não tem " + segmentos[i] + " (símbolo " + simbolo + ")");
            }
            atual = aninhado.orElse(atual);
        }
        return Optional.empty();
    }

    private Optional<Class<?>> tipoAninhado(Class<?> classe, String nome) {
        return Arrays.stream(classe.getDeclaredClasses())
                .filter(aninhado -> aninhado.getSimpleName().equals(nome))
                .findFirst();
    }

    /** Método ou campo declarado, de qualquer visibilidade. O que o compilador gera não conta. */
    private boolean temMembro(Class<?> classe, String nome) {
        return Stream.concat(Arrays.stream(classe.getDeclaredMethods()), Arrays.stream(classe.getDeclaredFields()))
                .filter(membro -> !membro.isSynthetic())
                .anyMatch(membro -> membro.getName().equals(nome));
    }
}
