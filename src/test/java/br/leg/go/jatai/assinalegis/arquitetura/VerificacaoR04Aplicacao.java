package br.leg.go.jatai.assinalegis.arquitetura;

/** R4: aplicacao só conhece aplicacao, aplicacao.porta e dominio; a porta, só porta e dominio. */
class VerificacaoR04Aplicacao extends RegraDeDependencia {

    VerificacaoR04Aplicacao() {
        super("R4", "aplicacao só conhece aplicacao, aplicacao.porta e dominio; a porta, só porta e dominio");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        if (!alvo.doProjeto()) {
            return false;
        }
        return origem.naCamada("aplicacao") && !alvo.naCamada("aplicacao", "aplicacao.porta", "dominio")
                || origem.naCamada("aplicacao.porta") && !alvo.naCamada("aplicacao.porta", "dominio");
    }
}
