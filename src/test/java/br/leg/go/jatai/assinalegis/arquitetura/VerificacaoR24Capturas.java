package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** R24: fora do legado, sem saída no console nem captura genérica; {@code RuntimeException}, só em Tentativa. */
class VerificacaoR24Capturas extends RegraDeFonte {

    private static final String CAPTURA = "catch\\s*\\(\\s*(?:final\\s+)?(?:java\\.lang\\.)?";
    private static final List<Pattern> SEMPRE = List.of(
            Pattern.compile("printStackTrace\\("),
            Pattern.compile("System\\.(?:out|err)"),
            Pattern.compile(CAPTURA + "Exception"),
            Pattern.compile(CAPTURA + "Throwable"));
    private static final Pattern RUNTIME = Pattern.compile(CAPTURA + "RuntimeException");

    VerificacaoR24Capturas() {
        super("R24", "texto proibido fora do legado");
    }

    @Override
    List<Pattern> proibidos(NomeDeClasse classe) {
        if (classe.legada()) {
            return List.of();
        }
        List<Pattern> proibidos = new ArrayList<>(SEMPRE);
        if (!classe.eh("aplicacao.Tentativa")) {
            proibidos.add(RUNTIME);
        }
        return proibidos;
    }
}
