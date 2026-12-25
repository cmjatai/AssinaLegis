package br.leg.go.jatai.assinalegis.arquitetura;

/** R10: fora da raiz, só ui conhece javafx. */
class VerificacaoR10Javafx extends RegraDeDependencia {

    VerificacaoR10Javafx() {
        super("R10", "fora da raiz, só ui conhece javafx");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return origem.doProjeto() && !origem.naCamada("", "ui") && alvo.comecaCom("javafx.");
    }
}
