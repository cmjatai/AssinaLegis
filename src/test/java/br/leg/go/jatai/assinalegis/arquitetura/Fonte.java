package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.List;

/** O texto de um arquivo {@code .java}, linha a linha. */
record Fonte(NomeDeClasse classe, List<String> linhas) {
}
