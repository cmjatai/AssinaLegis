package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.Set;

/** R11: fora da raiz, cada biblioteca só no seu adaptador. */
class VerificacaoR11Bibliotecas extends RegraDeDependencia {

    private static final Set<String> CHAVES = Set.of("java.security.KeyStore", "java.security.PrivateKey",
            "java.security.Provider");

    VerificacaoR11Bibliotecas() {
        super("R11", "fora da raiz, cada biblioteca só no seu adaptador");
    }

    @Override
    boolean proibida(NomeDeClasse origem, NomeDeClasse alvo) {
        if (!origem.doProjeto() || origem.naCamada("")) {
            return false;
        }
        if (alvo.comecaCom("com.fasterxml.jackson.")) {
            return !origem.emAdaptador();
        }
        String dono = dono(alvo);
        return dono != null && !origem.naCamada(dono);
    }

    private String dono(NomeDeClasse alvo) {
        if (alvo.comecaCom("okhttp3.") || alvo.comecaCom("okio.") || alvo.comecaCom("java.net.http.")) {
            return "infra.servidor";
        }
        if (alvo.comecaCom("org.apache.")) {
            return "infra.pdf";
        }
        if (alvo.comecaCom("org.bouncycastle.") || CHAVES.contains(alvo.nome())) {
            return "infra.certificado";
        }
        return alvo.comecaCom("java.util.prefs.") ? "infra.preferencias" : null;
    }
}
