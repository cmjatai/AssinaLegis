package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** R13: o {@code fx:controller} existe, está na raiz ou em {@code ui}, e o FXML, na pasta do pacote dele. */
class VerificacaoR13Controladores implements Verificacao {

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        Set<String> existentes = projeto.tipos().stream().map(Class::getName).collect(Collectors.toSet());
        List<Violacao> violacoes = new ArrayList<>();
        for (Tela tela : projeto.telas()) {
            NomeDeClasse controlador = new NomeDeClasse(tela.controlador());
            String motivo = null;
            if (!existentes.contains(tela.controlador())) {
                motivo = "o fx:controller não existe";
            } else if (!controlador.naCamada("", "ui")) {
                motivo = "o controlador fica na raiz ou em ui";
            } else if (!controlador.pacote().equals(tela.pacoteDaPasta())) {
                motivo = "o FXML fica na pasta do pacote do controlador";
            }
            if (motivo != null) {
                violacoes.add(new Violacao("R13", tela.arquivo(), tela.controlador(), motivo));
            }
        }
        return violacoes;
    }
}
