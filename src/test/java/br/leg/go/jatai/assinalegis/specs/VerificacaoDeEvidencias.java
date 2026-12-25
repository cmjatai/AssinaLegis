package br.leg.go.jatai.assinalegis.specs;

import br.leg.go.jatai.assinalegis.specs.Evidencia.EvidenciaDeLinha;
import br.leg.go.jatai.assinalegis.specs.Evidencia.EvidenciaDeSimbolo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/** Strategy: toda regra e todo risco com evidência, e toda evidência apontando para o que existe (SPEC-EVID). */
class VerificacaoDeEvidencias implements Verificacao {

    private static final String DESCRITOR_DE_MODULO = "module-info.java";

    private final ResolvedorDeSimbolo resolvedor;

    VerificacaoDeEvidencias(ResolvedorDeSimbolo resolvedor) {
        this.resolvedor = resolvedor;
    }

    @Override
    public List<Achado> verificar(AcervoDeSpecs acervo) throws IOException {
        List<Achado> achados = new ArrayList<>();
        for (Spec spec : acervo.specs()) {
            for (Regra regra : spec.entradas()) {
                if (regra.evidencias().isEmpty() && exigeEvidencia(regra)) {
                    achados.add(achado(spec, regra, "sem evidência"));
                }
                for (Evidencia evidencia : regra.evidencias()) {
                    problema(acervo.raiz(), evidencia).ifPresent(texto -> achados.add(achado(spec, regra, texto)));
                }
            }
        }
        return achados;
    }

    /** Entrada sem marcador válido já é achado da {@link VerificacaoDeIds}, e não é acusada de novo. */
    private boolean exigeEvidencia(Regra regra) {
        return regra.marcador().map(marcador -> switch (marcador) {
            case RETIRADA -> false;
            case DESEJADO, ACORDADO -> !regra.evidenciaACriar();
            case OBSERVADO, IMPLEMENTADO, CONFIRMADO -> true;
        }).orElse(false);
    }

    private Optional<String> problema(Path raiz, Evidencia evidencia) throws IOException {
        if (!Files.isRegularFile(raiz.resolve(evidencia.arquivo()))) {
            return Optional.of("evidência em arquivo que não existe: " + evidencia.arquivo());
        }
        return switch (evidencia) {
            case EvidenciaDeSimbolo simbolo -> citaSimbolo(simbolo.arquivo())
                    ? resolvedor.problema(simbolo.arquivo(), simbolo.simbolo())
                    : Optional.of("símbolo só se cita em arquivo Java: " + simbolo.arquivo());
            case EvidenciaDeLinha linha -> citaSimbolo(linha.arquivo())
                    ? Optional.of("em arquivo Java se cita o símbolo, e não a linha: " + linha.arquivo())
                    : problemaDeLinha(raiz, linha);
        };
    }

    private boolean citaSimbolo(Path arquivo) {
        return arquivo.toString().endsWith(".java") && !arquivo.endsWith(DESCRITOR_DE_MODULO);
    }

    private Optional<String> problemaDeLinha(Path raiz, EvidenciaDeLinha evidencia) throws IOException {
        long total;
        try (Stream<String> linhas = Files.lines(raiz.resolve(evidencia.arquivo()))) {
            total = linhas.count();
        }
        boolean valida = evidencia.primeira() >= 1
                && evidencia.primeira() <= evidencia.ultima()
                && evidencia.ultima() <= total;
        return valida ? Optional.empty() : Optional.of("%s tem %d linhas, e a evidência cita %d-%d".formatted(
                evidencia.arquivo(), total, evidencia.primeira(), evidencia.ultima()));
    }

    private Achado achado(Spec spec, Regra regra, String mensagem) {
        return new Achado(CodigoDeAchado.SPEC_EVID, spec.caminho(), regra.linha(), regra.idEscrito() + ": " + mensagem);
    }
}
