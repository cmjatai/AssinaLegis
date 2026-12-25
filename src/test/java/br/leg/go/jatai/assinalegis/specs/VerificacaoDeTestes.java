package br.leg.go.jatai.assinalegis.specs;

import br.leg.go.jatai.assinalegis.specs.AcervoDeSpecs.Definicao;
import br.leg.go.jatai.assinalegis.specs.Cabecalho.Campo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Strategy: a ligação entre testes e regras (TEST-ORFAO, TEST-FALTA, TEST-STATUS e TEST-CAB). Recebe as
 * marcas já lidas, e por isso é testada sem varrer classes.
 */
class VerificacaoDeTestes implements Verificacao {

    private final List<MarcaDeTeste> marcas;

    VerificacaoDeTestes(List<MarcaDeTeste> marcas) {
        this.marcas = List.copyOf(marcas);
    }

    @Override
    public List<Achado> verificar(AcervoDeSpecs acervo) {
        List<Achado> achados = new ArrayList<>();
        Map<IdDeRegra, Definicao> definicoes = acervo.definicoes();
        Set<String> prefixos = acervo.prefixos();
        for (MarcaDeTeste marca : marcas) {
            if (!prefixos.contains(marca.id().prefixo())) {
                continue;
            }
            Definicao definicao = definicoes.get(marca.id());
            if (definicao == null) {
                achados.add(doTeste(CodigoDeAchado.TEST_ORFAO, marca, "ID que não existe: " + marca.id()));
            } else {
                verificarSituacao(marca, definicao.regra(), achados);
                verificarCabecalho(marca, definicao.spec(), achados);
            }
        }
        verificarFaltas(definicoes, achados);
        return achados;
    }

    private void verificarSituacao(MarcaDeTeste marca, Regra regra, List<Achado> achados) {
        if (regra.eRisco()) {
            achados.add(doTeste(CodigoDeAchado.TEST_STATUS, marca, "teste ligado ao risco " + marca.id()));
            return;
        }
        regra.marcador().ifPresent(marcador -> {
            boolean aceitaTeste = switch (marcador) {
                case OBSERVADO, IMPLEMENTADO -> true;
                case DESEJADO, ACORDADO, RETIRADA, CONFIRMADO -> false;
            };
            if (!aceitaTeste) {
                achados.add(doTeste(CodigoDeAchado.TEST_STATUS, marca,
                        "teste ligado a " + marca.id() + ", que está " + marcador));
            }
        });
    }

    private void verificarCabecalho(MarcaDeTeste marca, Spec spec, List<Achado> achados) {
        boolean declarado = spec.cabecalho().caminhos(Campo.TESTES).stream().anyMatch(marca.arquivo()::startsWith);
        if (!declarado) {
            achados.add(new Achado(CodigoDeAchado.TEST_CAB, spec.caminho(), 1,
                    "\"" + Campo.TESTES.rotulo() + "\" não traz " + marca.arquivo()));
        }
    }

    private void verificarFaltas(Map<IdDeRegra, Definicao> definicoes, List<Achado> achados) {
        Set<IdDeRegra> ligados = marcas.stream().map(MarcaDeTeste::id).collect(Collectors.toSet());
        definicoes.forEach((id, definicao) -> {
            boolean implementada = definicao.regra().marcador().filter(Marcador.IMPLEMENTADO::equals).isPresent();
            if (implementada && !ligados.contains(id)) {
                achados.add(new Achado(CodigoDeAchado.TEST_FALTA, definicao.spec().caminho(),
                        definicao.regra().linha(), id + " está " + Marcador.IMPLEMENTADO + " e não tem teste ligado"));
            }
        });
    }

    /** A classe compilada não guarda a linha da anotação: o achado aponta a primeira do arquivo. */
    private Achado doTeste(CodigoDeAchado codigo, MarcaDeTeste marca, String mensagem) {
        return new Achado(codigo, marca.arquivo(), 1, mensagem);
    }
}
