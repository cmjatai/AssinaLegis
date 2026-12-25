package br.leg.go.jatai.assinalegis.arquitetura;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** R20: {@code dominio.Falha} é interface {@code sealed}, e {@code ui.TextoDaFalha} não tem {@code default}. */
class VerificacaoR20Falha implements Verificacao {

    private static final Pattern DEFAULT = Pattern.compile("\\bdefault\\b");

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        List<Violacao> violacoes = new ArrayList<>();
        for (Class<?> tipo : projeto.tipos()) {
            if (tipo.getName().equals(NomeDeClasse.RAIZ + ".dominio.Falha")
                    && !(tipo.isInterface() && tipo.isSealed())) {
                violacoes.add(new Violacao("R20", tipo.getName(), "declaração", "Falha é interface sealed"));
            }
        }
        for (Fonte fonte : projeto.fontes()) {
            if (fonte.classe().eh("ui.TextoDaFalha")
                    && fonte.linhas().stream().anyMatch(linha -> DEFAULT.matcher(linha).find())) {
                violacoes.add(new Violacao("R20", fonte.classe().nome(), "palavra default",
                        "o texto de cada falha é escrito caso a caso"));
            }
        }
        return violacoes;
    }
}
