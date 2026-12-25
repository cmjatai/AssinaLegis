package br.leg.go.jatai.assinalegis.arquitetura;

/** Uma violação: a regra, a classe (ou arquivo) e a dependência, ou o que foi achado nela. */
record Violacao(String regra, String classe, String dependencia, String motivo) {

    @Override
    public String toString() {
        return regra + " " + classe + " -> " + dependencia + ": " + motivo;
    }
}
