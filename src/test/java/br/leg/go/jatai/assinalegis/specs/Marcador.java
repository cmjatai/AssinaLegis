package br.leg.go.jatai.assinalegis.specs;

import java.util.Arrays;
import java.util.Optional;

/** Os marcadores de situação de uma regra ou de um risco. */
enum Marcador {
    OBSERVADO("observado", true, true),
    DESEJADO("desejado", true, false),
    ACORDADO("acordado", true, false),
    IMPLEMENTADO("implementado", true, false),
    RETIRADA("retirada", true, false),
    CONFIRMADO("confirmado", false, true);

    private final String texto;
    private final boolean valeEmRegra;
    private final boolean valeEmRisco;

    Marcador(String texto, boolean valeEmRegra, boolean valeEmRisco) {
        this.texto = texto;
        this.valeEmRegra = valeEmRegra;
        this.valeEmRisco = valeEmRisco;
    }

    boolean valeEm(boolean risco) {
        return risco ? valeEmRisco : valeEmRegra;
    }

    static Optional<Marcador> de(String texto) {
        return Arrays.stream(values()).filter(marcador -> marcador.texto.equals(texto)).findFirst();
    }

    @Override
    public String toString() {
        return "[" + texto + "]";
    }
}
