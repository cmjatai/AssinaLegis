package br.leg.go.jatai.assinalegis.specs;

import br.leg.go.jatai.assinalegis.specs.Cabecalho.Campo;
import br.leg.go.jatai.assinalegis.specs.Cabecalho.Valor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Strategy: campos do cabeçalho presentes e preenchidos, e caminhos que existem (SPEC-CAB). */
class VerificacaoDeCabecalho implements Verificacao {

    private static final List<Campo> CAMPOS_COM_CAMINHO = List.of(Campo.CODIGO_PRINCIPAL, Campo.TESTES);

    @Override
    public List<Achado> verificar(AcervoDeSpecs acervo) {
        List<Achado> achados = new ArrayList<>();
        for (Spec spec : acervo.specs()) {
            for (Campo campo : Campo.values()) {
                Optional<Valor> valor = spec.cabecalho().valor(campo);
                if (valor.isEmpty()) {
                    achados.add(achado(spec, 1, "falta a linha \"" + campo.rotulo() + "\""));
                } else if (valor.get().texto().isEmpty()) {
                    achados.add(achado(spec, valor.get().linha(), "\"" + campo.rotulo() + "\" está vazio"));
                } else if (CAMPOS_COM_CAMINHO.contains(campo)) {
                    for (Path caminho : spec.cabecalho().caminhos(campo)) {
                        if (!Files.exists(acervo.raiz().resolve(caminho))) {
                            achados.add(achado(spec, valor.get().linha(),
                                    "caminho de \"" + campo.rotulo() + "\" não existe: " + caminho));
                        }
                    }
                }
            }
        }
        return achados;
    }

    private Achado achado(Spec spec, int linha, String mensagem) {
        return new Achado(CodigoDeAchado.SPEC_CAB, spec.caminho(), linha, mensagem);
    }
}
