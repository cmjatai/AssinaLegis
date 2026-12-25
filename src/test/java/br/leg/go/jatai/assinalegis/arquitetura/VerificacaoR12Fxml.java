package br.leg.go.jatai.assinalegis.arquitetura;

/** R12: em ui, só CarregadorDeTela conhece FXMLLoader. */
class VerificacaoR12Fxml extends RegraDeDependencia {

    VerificacaoR12Fxml() {
        super("R12", "em ui, só CarregadorDeTela conhece FXMLLoader");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return origem.naCamada("ui") && !origem.eh("ui.CarregadorDeTela")
                && alvo.nome().equals("javafx.fxml.FXMLLoader");
    }
}
