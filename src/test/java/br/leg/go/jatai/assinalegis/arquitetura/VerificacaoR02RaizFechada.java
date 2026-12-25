package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.List;

/** R2: as classes da raiz são as da lista, que é fechada. */
class VerificacaoR02RaizFechada implements Verificacao {

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        return projeto.tipos().stream()
                .map(tipo -> new NomeDeClasse(tipo.getName()))
                .filter(classe -> classe.naCamada("") && !classe.legada() && !classe.eh("Montagem")
                        && !classe.eh("package-info"))
                .distinct()
                .map(classe -> new Violacao("R2", classe.nome(), classe.pacote(), "a raiz é fechada"))
                .toList();
    }
}
