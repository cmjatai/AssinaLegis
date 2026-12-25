package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** R26: em cada classe legada, cada medida é igual ao teto, que só diminui. Teto omitido vale zero. */
class VerificacaoR26TetoDoLegado implements Verificacao {

    private final Map<String, Map<MedidaDoLegado, Integer>> tetos;

    /** @param tetos teto por nome simples da classe legada */
    VerificacaoR26TetoDoLegado(Map<String, Map<MedidaDoLegado, Integer>> tetos) {
        this.tetos = tetos;
    }

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        var classes = new TreeSet<String>();
        tetos.keySet().forEach(simples -> classes.add(NomeDeClasse.RAIZ + "." + simples));
        projeto.fontes().stream().map(Fonte::classe).filter(NomeDeClasse::legada)
                .forEach(classe -> classes.add(classe.nome()));
        List<Violacao> violacoes = new ArrayList<>();
        for (String classe : classes) {
            Fonte fonte = projeto.fontes().stream().filter(f -> f.classe().nome().equals(classe)).findFirst()
                    .orElse(new Fonte(new NomeDeClasse(classe), List.of()));
            var teto = tetos.getOrDefault(classe.substring(NomeDeClasse.RAIZ.length() + 1), Map.of());
            for (MedidaDoLegado medida : MedidaDoLegado.values()) {
                long atual = medida.contar(fonte);
                int limite = teto.getOrDefault(medida, 0);
                if (atual != limite) {
                    String motivo = atual > limite
                            ? "acima do teto de " + limite
                            : "abaixo do teto de " + limite + ": baixe o número no ArquiteturaTest";
                    violacoes.add(new Violacao("R26", classe, medida + " em " + atual + " linha(s)", motivo));
                }
            }
        }
        return violacoes;
    }
}
