package br.leg.go.jatai.assinalegis.arquitetura;

/** R19: só aplicacao.Tentativa conhece OutOfMemoryError. */
class VerificacaoR19FaltaDeMemoria extends RegraDeDependencia {

    VerificacaoR19FaltaDeMemoria() {
        super("R19", "só aplicacao.Tentativa conhece OutOfMemoryError");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return !origem.eh("aplicacao.Tentativa") && alvo.nome().equals("java.lang.OutOfMemoryError");
    }
}
