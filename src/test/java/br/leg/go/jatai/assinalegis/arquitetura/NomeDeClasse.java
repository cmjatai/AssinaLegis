package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.Set;

/** Nome de uma classe. A classe interna conta como a classe de topo dela. */
record NomeDeClasse(String nome) {

    static final String RAIZ = "br.leg.go.jatai.assinalegis";

    private static final Set<String> LEGADAS = Set.of("Launcher", "App", "MainController",
            "DocumentViewerController", "ConfigController", "ConfigService", "ApiService", "TokenService",
            "AssinaturaService");

    NomeDeClasse {
        int interna = nome.indexOf('$');
        if (interna >= 0) {
            nome = nome.substring(0, interna);
        }
    }

    String pacote() {
        int ponto = nome.lastIndexOf('.');
        return ponto < 0 ? "" : nome.substring(0, ponto);
    }

    boolean doProjeto() {
        return nome.startsWith(RAIZ + ".");
    }

    /** O pacote relativo à raiz ({@code ""} para a própria raiz), ou {@code null} fora do projeto. */
    String camada() {
        if (!doProjeto()) {
            return null;
        }
        String pacote = pacote();
        return pacote.equals(RAIZ) ? "" : pacote.substring(RAIZ.length() + 1);
    }

    boolean naCamada(String... camadas) {
        String camada = camada();
        if (camada != null) {
            for (String aceita : camadas) {
                if (aceita.equals(camada)) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean emAdaptador() {
        return doProjeto() && camada().startsWith("infra.");
    }

    /** O nome relativo à raiz é o dado, como {@code Montagem} ou {@code ui.Execucao}. */
    boolean eh(String relativo) {
        return nome.equals(RAIZ + "." + relativo);
    }

    boolean legada() {
        return naCamada("") && LEGADAS.contains(nome.substring(RAIZ.length() + 1));
    }

    boolean comecaCom(String prefixo) {
        return nome.startsWith(prefixo);
    }

    @Override
    public String toString() {
        return nome;
    }
}
