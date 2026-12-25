package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.List;
import java.util.regex.Pattern;

/** R25: em {@code ui}, nenhum fonte usa a mensagem de uma exceção. */
class VerificacaoR25Mensagens extends RegraDeFonte {

    private static final List<Pattern> MENSAGEM = List.of(
            Pattern.compile("getMessage\\("), Pattern.compile("getLocalizedMessage\\("));

    VerificacaoR25Mensagens() {
        super("R25", "a ui não mostra mensagem de exceção");
    }

    @Override
    List<Pattern> proibidos(NomeDeClasse classe) {
        return classe.naCamada("ui") ? MENSAGEM : List.of();
    }
}
