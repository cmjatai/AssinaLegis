package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Template Method: a regra diz que textos são proibidos em cada fonte, e a base os procura por linha. */
abstract class RegraDeFonte implements Verificacao {

    private final String regra;
    private final String motivo;

    RegraDeFonte(String regra, String motivo) {
        this.regra = regra;
        this.motivo = motivo;
    }

    abstract List<Pattern> proibidos(NomeDeClasse classe);

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        List<Violacao> violacoes = new ArrayList<>();
        for (Fonte fonte : projeto.fontes()) {
            for (Pattern proibido : proibidos(fonte.classe())) {
                for (int i = 0; i < fonte.linhas().size(); i++) {
                    var achado = proibido.matcher(fonte.linhas().get(i));
                    if (achado.find()) {
                        violacoes.add(new Violacao(regra, fonte.classe().nome(),
                                "linha " + (i + 1) + " `" + achado.group() + "`", motivo));
                    }
                }
            }
        }
        return violacoes;
    }
}
