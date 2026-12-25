package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.ArrayList;
import java.util.List;

/** R22: campo de senha só em {@code ui.CampoDeSegredo}, que não usa {@code getText(}. */
class VerificacaoR22CampoDeSegredo extends RegraDeDependencia {

    VerificacaoR22CampoDeSegredo() {
        super("R22", "fora do legado, só ui.CampoDeSegredo conhece PasswordField");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return !origem.legada() && !origem.eh("ui.CampoDeSegredo")
                && alvo.nome().equals("javafx.scene.control.PasswordField");
    }

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        List<Violacao> violacoes = new ArrayList<>(super.verificar(projeto));
        for (Fonte fonte : projeto.fontes()) {
            if (fonte.classe().eh("ui.CampoDeSegredo")
                    && fonte.linhas().stream().anyMatch(linha -> linha.contains("getText("))) {
                violacoes.add(new Violacao("R22", fonte.classe().nome(), "getText(",
                        "CampoDeSegredo não usa getText("));
            }
        }
        return violacoes;
    }
}
