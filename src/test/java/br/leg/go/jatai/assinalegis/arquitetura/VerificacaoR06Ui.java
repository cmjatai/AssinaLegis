package br.leg.go.jatai.assinalegis.arquitetura;

/** R6: do projeto, ui só conhece ui, aplicacao e dominio. */
class VerificacaoR06Ui extends RegraDeDependencia {

    VerificacaoR06Ui() {
        super("R6", "do projeto, ui só conhece ui, aplicacao e dominio");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return origem.naCamada("ui") && alvo.doProjeto() && !alvo.naCamada("ui", "aplicacao", "dominio");
    }
}
