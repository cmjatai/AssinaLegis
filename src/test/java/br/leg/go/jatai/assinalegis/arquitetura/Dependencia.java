package br.leg.go.jatai.assinalegis.arquitetura;

/** Uma classe que conhece outra. */
record Dependencia(NomeDeClasse origem, NomeDeClasse alvo) {

    Dependencia(String origem, String alvo) {
        this(new NomeDeClasse(origem), new NomeDeClasse(alvo));
    }
}
