package br.leg.go.jatai.assinalegis.specs;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Uma spec lida.
 *
 * @param caminho relativo à raiz do repositório
 */
record Spec(Path caminho, Cabecalho cabecalho, List<Regra> regras, List<Regra> riscos, List<Duvida> duvidas) {

    /** Regras e riscos, na ordem em que aparecem. */
    List<Regra> entradas() {
        return Stream.concat(regras.stream(), riscos.stream())
                .sorted((a, b) -> Integer.compare(a.linha(), b.linha()))
                .toList();
    }

    /** O prefixo da spec: o da primeira entrada com ID válido. */
    Optional<String> prefixo() {
        return entradas().stream().flatMap(entrada -> entrada.id().stream()).map(IdDeRegra::prefixo).findFirst();
    }
}
