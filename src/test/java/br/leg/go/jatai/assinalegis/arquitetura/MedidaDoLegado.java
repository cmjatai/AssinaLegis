package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.regex.Pattern;

/** O que a R26 conta, uma linha por vez. */
enum MedidaDoLegado {

    THREAD("new Thread\\("),
    RUN_LATER("Platform\\.runLater\\("),
    GET_INSTANCE("getInstance\\(\\)"),
    PRINT_STACK_TRACE("printStackTrace\\("),
    CONSOLE("System\\.(?:out|err)"),
    CATCH_EXCEPTION("catch \\(Exception");

    private final Pattern padrao;

    MedidaDoLegado(String padrao) {
        this.padrao = Pattern.compile(padrao);
    }

    long contar(Fonte fonte) {
        return fonte.linhas().stream().filter(linha -> padrao.matcher(linha).find()).count();
    }
}
