package br.leg.go.jatai.assinalegis.arquitetura;

/** R7: o adaptador só conhece a si mesmo, a porta, o dominio e os quatro serviços legados. */
class VerificacaoR07Adaptador extends RegraDeDependencia {

    VerificacaoR07Adaptador() {
        super("R7", "o adaptador só conhece a si mesmo, a porta, o dominio e os quatro serviços legados");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return origem.emAdaptador() && alvo.doProjeto()
                && !alvo.naCamada(origem.camada(), "aplicacao.porta", "dominio")
                && !(alvo.eh("ConfigService") || alvo.eh("ApiService") || alvo.eh("TokenService")
                        || alvo.eh("AssinaturaService"));
    }
}
