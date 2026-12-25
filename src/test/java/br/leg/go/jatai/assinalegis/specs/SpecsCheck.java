package br.leg.go.jatai.assinalegis.specs;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Facade: carrega as specs, aplica todas as verificações e devolve os achados em ordem. */
class SpecsCheck {

    private final RepositorioDeSpecs repositorio;
    private final List<Verificacao> verificacoes;

    SpecsCheck(RepositorioDeSpecs repositorio, List<Verificacao> verificacoes) {
        this.repositorio = repositorio;
        this.verificacoes = List.copyOf(verificacoes);
    }

    List<Achado> conferir() throws IOException {
        AcervoDeSpecs acervo = repositorio.carregar();
        List<Achado> achados = new ArrayList<>();
        for (Verificacao verificacao : verificacoes) {
            achados.addAll(verificacao.verificar(acervo));
        }
        return achados.stream().distinct().sorted().toList();
    }
}
