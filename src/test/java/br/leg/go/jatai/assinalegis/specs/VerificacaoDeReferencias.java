package br.leg.go.jatai.assinalegis.specs;

import br.leg.go.jatai.assinalegis.specs.AcervoDeSpecs.Definicao;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Strategy: citações de regra que não existe (REF-ORFA) ou que foi retirada (REF-RETIRADO). */
class VerificacaoDeReferencias implements Verificacao {

    private static final Path PASTA_DAS_SPECS = AcervoDeSpecs.INDICE.getParent();

    private final List<Referencia> referencias;

    VerificacaoDeReferencias(List<Referencia> referencias) {
        this.referencias = List.copyOf(referencias);
    }

    @Override
    public List<Achado> verificar(AcervoDeSpecs acervo) {
        List<Achado> achados = new ArrayList<>();
        Map<IdDeRegra, Definicao> definicoes = acervo.definicoes();
        Set<String> prefixos = acervo.prefixos();
        for (Referencia referencia : referencias) {
            Definicao definicao = definicoes.get(referencia.id());
            if (definicao == null) {
                if (prefixos.contains(referencia.id().prefixo())) {
                    achados.add(achado(CodigoDeAchado.REF_ORFA, referencia, "cita ID que não existe: "));
                }
            } else if (retirada(definicao.regra()) && !referencia.arquivo().startsWith(PASTA_DAS_SPECS)) {
                achados.add(achado(CodigoDeAchado.REF_RETIRADO, referencia, "cita regra retirada: "));
            }
        }
        return achados;
    }

    private boolean retirada(Regra regra) {
        return regra.marcador().filter(Marcador.RETIRADA::equals).isPresent();
    }

    private Achado achado(CodigoDeAchado codigo, Referencia referencia, String mensagem) {
        return new Achado(codigo, referencia.arquivo(), referencia.linha(), mensagem + referencia.id());
    }
}
