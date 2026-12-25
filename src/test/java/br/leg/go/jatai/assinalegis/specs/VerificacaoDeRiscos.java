package br.leg.go.jatai.assinalegis.specs;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Strategy: risco no repositório público, e risco Crítico ou Alto sem a dúvida que pede a decisão
 * (SPEC-SEG). A mensagem traz só o ID.
 */
class VerificacaoDeRiscos implements Verificacao {

    private static final Pattern DUVIDA_CITADA = Pattern.compile("\\bD(\\d{1,4})\\b");

    private final Ambiente ambiente;

    VerificacaoDeRiscos(Ambiente ambiente) {
        this.ambiente = ambiente;
    }

    @Override
    public List<Achado> verificar(AcervoDeSpecs acervo) {
        List<Achado> achados = new ArrayList<>();
        for (Spec spec : acervo.specs()) {
            for (Regra risco : spec.riscos()) {
                if (ambiente.publico()) {
                    achados.add(achado(spec, risco, "só pode ir ao repositório interno"));
                }
                if (risco.severidade().filter(Severidade::exigeDuvida).isPresent() && !apontaDuvida(spec, risco)) {
                    achados.add(achado(spec, risco, "não aponta para uma dúvida D<n> existente"));
                }
            }
        }
        return achados;
    }

    private boolean apontaDuvida(Spec spec, Regra risco) {
        return DUVIDA_CITADA.matcher(risco.texto()).results()
                .map(citada -> Integer.parseInt(citada.group(1)))
                .anyMatch(numero -> spec.duvidas().stream().anyMatch(duvida -> duvida.numero() == numero));
    }

    private Achado achado(Spec spec, Regra risco, String mensagem) {
        return new Achado(CodigoDeAchado.SPEC_SEG, spec.caminho(), risco.linha(), risco.idEscrito() + " " + mensagem);
    }
}
