package br.leg.go.jatai.assinalegis.specs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Strategy: IDs repetidos (SPEC-DUP), forma do ID e das marcas (SPEC-FMT) e prefixos (SPEC-PREFIXO). */
class VerificacaoDeIds implements Verificacao {

    @Override
    public List<Achado> verificar(AcervoDeSpecs acervo) {
        List<Achado> achados = new ArrayList<>();
        Map<IdDeRegra, String> definidos = new HashMap<>();
        Map<String, Spec> donos = new HashMap<>();
        for (Spec spec : acervo.specs()) {
            for (Regra regra : spec.entradas()) {
                verificarForma(spec, regra, achados);
                regra.id().ifPresent(id -> {
                    String lugar = spec.caminho() + ":" + regra.linha();
                    String anterior = definidos.putIfAbsent(id, lugar);
                    if (anterior != null) {
                        achados.add(achado(CodigoDeAchado.SPEC_DUP, spec, regra, id + " já definido em " + anterior));
                    }
                });
            }
            verificarPrefixos(spec, donos, achados);
        }
        return achados;
    }

    private void verificarForma(Spec spec, Regra regra, List<Achado> achados) {
        if (regra.id().isEmpty()) {
            achados.add(achado(CodigoDeAchado.SPEC_FMT, spec, regra, "ID fora do formato: " + regra.idEscrito()));
        }
        if (regra.marcador().isEmpty()) {
            achados.add(achado(CodigoDeAchado.SPEC_FMT, spec, regra,
                    regra.idEscrito() + " com marcador ausente ou inválido: " + regra.marcas()));
        } else if (regra.eRisco() && regra.severidade().isEmpty()) {
            achados.add(achado(CodigoDeAchado.SPEC_FMT, spec, regra, regra.idEscrito() + " sem severidade válida"));
        } else if (regra.marcas().size() != (regra.eRisco() ? 2 : 1)) {
            achados.add(achado(CodigoDeAchado.SPEC_FMT, spec, regra,
                    regra.idEscrito() + " com marca a mais: " + regra.marcas()));
        }
    }

    private void verificarPrefixos(Spec spec, Map<String, Spec> donos, List<Achado> achados) {
        if (spec.prefixo().isEmpty()) {
            return;
        }
        String daSpec = spec.prefixo().get();
        List<String> vistos = new ArrayList<>();
        for (Regra regra : spec.entradas()) {
            String prefixo = regra.id().map(IdDeRegra::prefixo).orElse(daSpec);
            if (vistos.contains(prefixo)) {
                continue;
            }
            vistos.add(prefixo);
            if (prefixo.equals(IdDeRegra.PREFIXO_RESERVADO)) {
                achados.add(achado(CodigoDeAchado.SPEC_PREFIXO, spec, regra, prefixo + " é reservado para exemplos"));
            }
            if (!prefixo.equals(daSpec)) {
                achados.add(achado(CodigoDeAchado.SPEC_PREFIXO, spec, regra,
                        "segundo prefixo na spec: " + prefixo + ", além de " + daSpec));
            }
            Spec dono = donos.putIfAbsent(prefixo, spec);
            if (dono != null) {
                achados.add(achado(CodigoDeAchado.SPEC_PREFIXO, spec, regra,
                        "prefixo " + prefixo + " já usado em " + dono.caminho()));
            }
        }
    }

    private Achado achado(CodigoDeAchado codigo, Spec spec, Regra regra, String mensagem) {
        return new Achado(codigo, spec.caminho(), regra.linha(), mensagem);
    }
}
