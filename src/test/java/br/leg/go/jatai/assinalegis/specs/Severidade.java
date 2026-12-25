package br.leg.go.jatai.assinalegis.specs;

import java.util.Arrays;
import java.util.Optional;

/** A severidade de um risco de segurança. */
enum Severidade {
    CRITICA("Crítica", true),
    ALTA("Alta", true),
    MEDIA("Média", false),
    BAIXA("Baixa", false);

    private final String texto;
    private final boolean exigeDuvida;

    Severidade(String texto, boolean exigeDuvida) {
        this.texto = texto;
        this.exigeDuvida = exigeDuvida;
    }

    /** Risco Crítico ou Alto aponta para uma dúvida que pede a decisão de correção. */
    boolean exigeDuvida() {
        return exigeDuvida;
    }

    static Optional<Severidade> de(String texto) {
        return Arrays.stream(values()).filter(severidade -> severidade.texto.equals(texto)).findFirst();
    }
}
