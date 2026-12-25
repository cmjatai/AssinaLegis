package br.leg.go.jatai.assinalegis.arquitetura;

/** R3: do projeto, dominio só conhece dominio. */
class VerificacaoR03Dominio extends RegraDeDependencia {

    VerificacaoR03Dominio() {
        super("R3", "do projeto, dominio só conhece dominio");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return origem.naCamada("dominio") && alvo.doProjeto() && !alvo.naCamada("dominio");
    }
}
