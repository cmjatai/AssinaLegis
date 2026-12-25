package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.ArrayList;
import java.util.List;

/** R14: pacote de controlador aberto a {@code javafx.fxml}, e só a raiz exportada. */
class VerificacaoR14Modulo implements Verificacao {

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        var modulo = projeto.modulo();
        if (modulo == null) {
            return List.of(new Violacao("R14", "module-info", "module-info.class", "não há o que conferir"));
        }
        List<Violacao> violacoes = new ArrayList<>();
        projeto.telas().stream()
                .map(tela -> new NomeDeClasse(tela.controlador()).pacote())
                .distinct()
                .filter(pacote -> modulo.opens().stream().noneMatch(
                        aberto -> aberto.source().equals(pacote) && aberto.targets().contains("javafx.fxml")))
                .forEach(pacote -> violacoes.add(new Violacao("R14", "module-info", pacote,
                        "falta opens ... to javafx.fxml")));
        modulo.exports().stream()
                .filter(exportado -> !exportado.source().equals(NomeDeClasse.RAIZ))
                .forEach(exportado -> violacoes.add(new Violacao("R14", "module-info", exportado.source(),
                        "o módulo só exporta a raiz")));
        return violacoes;
    }
}
