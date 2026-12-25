package br.leg.go.jatai.assinalegis.specs;

import java.util.List;
import java.util.Optional;

/**
 * Uma regra ou um risco, como está escrito na spec, mesmo que fora do formato: quem julga é a
 * {@link VerificacaoDeIds}.
 *
 * @param idEscrito        o ID como escrito
 * @param marcas           o que vem entre colchetes depois do ID, na ordem
 * @param texto            o restante da entrada, numa linha só
 * @param evidenciaACriar  se a evidência declarada é "a criar"
 * @param linha            a linha em que a entrada começa
 */
record Regra(String idEscrito, List<String> marcas, String texto, List<Evidencia> evidencias,
             boolean evidenciaACriar, int linha) {

    Optional<IdDeRegra> id() {
        return IdDeRegra.de(idEscrito);
    }

    boolean eRisco() {
        return idEscrito.contains("-SEG-");
    }

    /** O marcador, se há exatamente um e ele vale para o tipo da entrada (regra ou risco). */
    Optional<Marcador> marcador() {
        List<Marcador> marcadores = marcas.stream().flatMap(marca -> Marcador.de(marca).stream()).toList();
        return marcadores.size() == 1 && marcadores.get(0).valeEm(eRisco())
                ? Optional.of(marcadores.get(0))
                : Optional.empty();
    }

    /** A severidade do risco. Regra comum não tem. */
    Optional<Severidade> severidade() {
        return eRisco() ? marcas.stream().flatMap(marca -> Severidade.de(marca).stream()).findFirst() : Optional.empty();
    }
}
