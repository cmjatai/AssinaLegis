package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.Set;

/** R9: de fora do projeto, dominio e aplicacao só conhecem a lista fechada do JDK. */
class VerificacaoR09Jdk extends RegraDeDependencia {

    private static final Set<String> PACOTES = Set.of("java.util", "java.util.function", "java.util.stream",
            "java.util.regex", "java.math", "java.text");
    private static final Set<String> CLASSES = Set.of("java.io.InputStream", "java.nio.file.Path",
            "java.net.URI", "java.awt.image.BufferedImage");

    VerificacaoR09Jdk() {
        super("R9", "de fora do projeto, dominio e aplicacao só conhecem a lista fechada do JDK");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        if (!origem.naCamada("dominio", "aplicacao", "aplicacao.porta") || alvo.doProjeto()) {
            return false;
        }
        String pacote = alvo.pacote();
        boolean comSubpacotes = pacote.equals("java.lang") || pacote.startsWith("java.lang.")
                || pacote.equals("java.time") || pacote.startsWith("java.time.");
        return !comSubpacotes && !PACOTES.contains(pacote) && !CLASSES.contains(alvo.nome());
    }
}
