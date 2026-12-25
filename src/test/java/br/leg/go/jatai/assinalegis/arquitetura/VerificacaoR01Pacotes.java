package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.List;
import java.util.Set;

/** R1: toda classe está num dos pacotes do contrato. */
class VerificacaoR01Pacotes implements Verificacao {

    private static final Set<String> CAMADAS = Set.of("", "dominio", "aplicacao", "aplicacao.porta", "ui",
            "infra.servidor", "infra.certificado", "infra.pdf", "infra.preferencias", "infra.arquivos");

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        return projeto.tipos().stream()
                .map(tipo -> new NomeDeClasse(tipo.getName()))
                .filter(classe -> !classe.doProjeto() || !CAMADAS.contains(classe.camada()))
                .distinct()
                .map(classe -> new Violacao("R1", classe.nome(), classe.pacote(), "pacote fora do contrato"))
                .toList();
    }
}
