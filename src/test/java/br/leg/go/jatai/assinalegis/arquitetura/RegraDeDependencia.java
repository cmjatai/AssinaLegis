package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.List;

/** Template Method: a regra diz que dependência é proibida, e a base percorre as do projeto. */
abstract class RegraDeDependencia implements Verificacao {

    private final String regra;
    private final String motivo;

    RegraDeDependencia(String regra, String motivo) {
        this.regra = regra;
        this.motivo = motivo;
    }

    abstract boolean proibida(NomeDeClasse origem, NomeDeClasse alvo);

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        return projeto.dependencias().stream()
                .filter(d -> !d.origem().equals(d.alvo()) && proibida(d.origem(), d.alvo()))
                .distinct()
                .map(d -> new Violacao(regra, d.origem().nome(), d.alvo().nome(), motivo))
                .toList();
    }
}
