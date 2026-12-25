package br.leg.go.jatai.assinalegis.specs;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tudo o que as verificações consultam: as specs lidas e o índice delas.
 *
 * @param raiz a raiz do repositório
 */
record AcervoDeSpecs(Path raiz, List<Spec> specs, List<LinhaDoIndice> indice) {

    /** O arquivo do índice, relativo à raiz. */
    static final Path INDICE = Path.of("docs", "specs", "README.md");

    /** Uma linha da tabela do índice. O caminho da spec é relativo à raiz. */
    record LinhaDoIndice(Path spec, int linha) {}

    /** Uma entrada e a spec em que ela está. */
    record Definicao(Spec spec, Regra regra) {}

    /** As entradas por ID válido. De ID repetido, fica a primeira definição. */
    Map<IdDeRegra, Definicao> definicoes() {
        return specs.stream()
                .flatMap(spec -> spec.entradas().stream().map(regra -> new Definicao(spec, regra)))
                .filter(definicao -> definicao.regra().id().isPresent())
                .collect(Collectors.toMap(definicao -> definicao.regra().id().orElseThrow(),
                        definicao -> definicao, (primeira, repetida) -> primeira));
    }

    /** Os prefixos em uso. Citação com outro prefixo não é referência a regra. */
    Set<String> prefixos() {
        return definicoes().keySet().stream()
                .map(IdDeRegra::prefixo)
                .filter(prefixo -> !prefixo.equals(IdDeRegra.PREFIXO_RESERVADO))
                .collect(Collectors.toSet());
    }
}
