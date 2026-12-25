package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.Arrays;
import java.util.List;

/** Monta em memória as entradas das regras. Os nomes são relativos à raiz do projeto. */
final class Amostra {

    static final String R = NomeDeClasse.RAIZ + ".";

    private Amostra() {
    }

    /** Nome com {@code java}, {@code javafx}, {@code org}, {@code com} ou {@code okhttp3} fica como está. */
    static String nome(String nome) {
        return nome.matches("(java|javax|javafx|org|com|okhttp3|okio)\\..*") ? nome : R + nome;
    }

    static Projeto dependencia(String origem, String alvo) {
        return Projeto.vazio().comDependencias(new Dependencia(nome(origem), nome(alvo)));
    }

    static Fonte fonte(String classe, String... linhas) {
        return new Fonte(new NomeDeClasse(nome(classe)), Arrays.asList(linhas));
    }

    static List<String> achados(Verificacao regra, Projeto projeto) {
        return regra.verificar(projeto).stream().map(v -> v.regra() + " " + v.dependencia()).toList();
    }
}
