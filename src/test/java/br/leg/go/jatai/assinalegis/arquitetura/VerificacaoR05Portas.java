package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.List;

/** R5: todo tipo de topo de {@code aplicacao.porta} é interface. */
class VerificacaoR05Portas implements Verificacao {

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        return projeto.tipos().stream()
                .filter(tipo -> tipo.getEnclosingClass() == null && !tipo.isInterface())
                .filter(tipo -> new NomeDeClasse(tipo.getName()).naCamada("aplicacao.porta"))
                .map(tipo -> new Violacao("R5", tipo.getName(), "tipo de topo", "a porta é interface"))
                .toList();
    }
}
