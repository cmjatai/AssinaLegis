package br.leg.go.jatai.assinalegis.arquitetura;

/** R8: na raiz, só Montagem conhece infra e a porta, e só App conhece Montagem. */
class VerificacaoR08Raiz extends RegraDeDependencia {

    VerificacaoR08Raiz() {
        super("R8", "na raiz, só Montagem conhece infra e a porta, e só App conhece Montagem");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        boolean adaptadorOuPorta = alvo.emAdaptador() || alvo.naCamada("infra", "aplicacao.porta");
        return origem.naCamada("") && !origem.eh("Montagem") && adaptadorOuPorta
                || alvo.eh("Montagem") && !origem.eh("App");
    }
}
