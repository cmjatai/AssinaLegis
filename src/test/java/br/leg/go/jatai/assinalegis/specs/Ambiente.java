package br.leg.go.jatai.assinalegis.specs;

/**
 * Onde a checagem roda.
 *
 * @param branch  o branch ativo, ou vazio se não há um
 * @param ci      se é uma execução do CI
 * @param destino o branch de destino do PR, ou vazio se não é PR
 */
record Ambiente(String branch, boolean ci, String destino) {

    private static final String PRINCIPAL = "main";

    /** Se o que está no repositório é público ou está a caminho de ser. */
    boolean publico() {
        return ci || branch.equals(PRINCIPAL) || destino.equals(PRINCIPAL);
    }
}
