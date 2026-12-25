package br.leg.go.jatai.assinalegis.arquitetura;

/** R23: só infra.arquivos e Montagem conhecem java.util.logging. */
class VerificacaoR23Log extends RegraDeDependencia {

    VerificacaoR23Log() {
        super("R23", "só infra.arquivos e Montagem conhecem java.util.logging");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return !origem.naCamada("infra.arquivos") && !origem.eh("Montagem") && alvo.comecaCom("java.util.logging.");
    }
}
