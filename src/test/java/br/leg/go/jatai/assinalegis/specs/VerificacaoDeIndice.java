package br.leg.go.jatai.assinalegis.specs;

import br.leg.go.jatai.assinalegis.specs.AcervoDeSpecs.LinhaDoIndice;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Strategy: toda spec no índice, e toda linha do índice com a sua spec (SPEC-IND). */
class VerificacaoDeIndice implements Verificacao {

    @Override
    public List<Achado> verificar(AcervoDeSpecs acervo) {
        List<Achado> achados = new ArrayList<>();
        Set<Path> existentes = acervo.specs().stream().map(Spec::caminho).collect(Collectors.toSet());
        Set<Path> indexadas = acervo.indice().stream().map(LinhaDoIndice::spec).collect(Collectors.toSet());
        for (Spec spec : acervo.specs()) {
            if (!indexadas.contains(spec.caminho())) {
                achados.add(new Achado(CodigoDeAchado.SPEC_IND, spec.caminho(), 1,
                        "spec sem linha no índice de " + AcervoDeSpecs.INDICE));
            }
        }
        for (LinhaDoIndice linha : acervo.indice()) {
            if (!existentes.contains(linha.spec())) {
                achados.add(new Achado(CodigoDeAchado.SPEC_IND, AcervoDeSpecs.INDICE, linha.linha(),
                        "linha do índice sem spec: " + linha.spec()));
            }
        }
        return achados;
    }
}
