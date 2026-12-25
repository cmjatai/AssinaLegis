package br.leg.go.jatai.assinalegis.specs;

import java.nio.file.Path;
import java.util.Comparator;

/**
 * Um problema encontrado. A mensagem cita IDs e caminhos, nunca o texto da regra ou do risco: o
 * relatório sai no log do CI, que é público.
 *
 * @param arquivo caminho relativo à raiz do repositório
 * @param linha   linha do arquivo, a partir de 1
 */
record Achado(CodigoDeAchado codigo, Path arquivo, int linha, String mensagem) implements Comparable<Achado> {

    private static final Comparator<Achado> ORDEM = Comparator
            .comparing((Achado achado) -> achado.arquivo().toString())
            .thenComparingInt(Achado::linha)
            .thenComparing(Achado::codigo)
            .thenComparing(Achado::mensagem);

    @Override
    public int compareTo(Achado outro) {
        return ORDEM.compare(this, outro);
    }

    @Override
    public String toString() {
        return "%s %s:%d %s".formatted(codigo.rotulo(), arquivo.toString().replace('\\', '/'), linha, mensagem);
    }
}
