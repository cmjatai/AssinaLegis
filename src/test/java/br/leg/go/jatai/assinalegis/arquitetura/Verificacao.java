package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.List;

/** Strategy: uma linha da tabela "Conferido por código" de {@code docs/arquitetura.md}. */
interface Verificacao {

    List<Violacao> verificar(Projeto projeto);
}
