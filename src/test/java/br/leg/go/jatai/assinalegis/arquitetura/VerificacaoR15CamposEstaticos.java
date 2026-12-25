package br.leg.go.jatai.assinalegis.arquitetura;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * R15: campo {@code static} é {@code final}; fora de {@code dominio} e de enum, nenhum é do tipo da própria
 * classe, nem da classe de topo dela.
 */
class VerificacaoR15CamposEstaticos implements Verificacao {

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        List<Violacao> violacoes = new ArrayList<>();
        for (Class<?> tipo : projeto.tipos()) {
            NomeDeClasse classe = new NomeDeClasse(tipo.getName());
            if (!classe.naCamada("dominio", "aplicacao", "aplicacao.porta", "ui") && !classe.emAdaptador()) {
                continue;
            }
            for (Field campo : tipo.getDeclaredFields()) {
                if (!Modifier.isStatic(campo.getModifiers())) {
                    continue;
                }
                if (!Modifier.isFinal(campo.getModifiers())) {
                    violacoes.add(violacao(classe, campo, "campo static sem final"));
                }
                boolean daPropriaClasse = campo.getType() == tipo
                        || campo.getType().getName().equals(classe.nome());
                if (daPropriaClasse && !classe.naCamada("dominio") && !tipo.isEnum()) {
                    violacoes.add(violacao(classe, campo, "campo static do tipo da própria classe"));
                }
            }
        }
        return violacoes;
    }

    private Violacao violacao(NomeDeClasse classe, Field campo, String motivo) {
        return new Violacao("R15", classe.nome(), "campo " + campo.getName(), motivo);
    }
}
