package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.Set;

/** R17: fora do legado, só Montagem cria threads e executores. */
class VerificacaoR17Threads extends RegraDeDependencia {

    private static final Set<String> CRIADORAS = Set.of("java.lang.Thread", "java.util.concurrent.Executors",
            "java.util.concurrent.ThreadPoolExecutor", "java.util.concurrent.ScheduledThreadPoolExecutor",
            "java.util.concurrent.ForkJoinPool");

    VerificacaoR17Threads() {
        super("R17", "fora do legado, só Montagem cria threads e executores");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        return !origem.legada() && !origem.eh("Montagem") && CRIADORAS.contains(alvo.nome());
    }
}
