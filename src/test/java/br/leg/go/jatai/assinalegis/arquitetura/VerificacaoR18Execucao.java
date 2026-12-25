package br.leg.go.jatai.assinalegis.arquitetura;

/** R18: em ui, só Execucao conhece javafx.concurrent e Platform. */
class VerificacaoR18Execucao extends RegraDeDependencia {

    VerificacaoR18Execucao() {
        super("R18", "em ui, só Execucao conhece javafx.concurrent e Platform");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return origem.naCamada("ui") && !origem.eh("ui.Execucao")
                && (alvo.comecaCom("javafx.concurrent.") || alvo.nome().equals("javafx.application.Platform"));
    }
}
