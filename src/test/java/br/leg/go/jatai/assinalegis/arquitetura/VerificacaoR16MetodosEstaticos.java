package br.leg.go.jatai.assinalegis.arquitetura;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/** R16: em {@code aplicacao}, {@code infra} e {@code ui}, só método privado é {@code static}. */
class VerificacaoR16MetodosEstaticos implements Verificacao {

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        List<Violacao> violacoes = new ArrayList<>();
        for (Class<?> tipo : projeto.tipos()) {
            NomeDeClasse classe = new NomeDeClasse(tipo.getName());
            if (!classe.naCamada("aplicacao", "aplicacao.porta", "ui") && !classe.emAdaptador()) {
                continue;
            }
            for (Method metodo : tipo.getDeclaredMethods()) {
                int modificadores = metodo.getModifiers();
                if (Modifier.isStatic(modificadores) && !Modifier.isPrivate(modificadores)
                        && !metodo.isSynthetic() && !doEnum(tipo, metodo)) {
                    violacoes.add(new Violacao("R16", classe.nome(), "método " + metodo.getName(),
                            "método static que não é private"));
                }
            }
        }
        return violacoes;
    }

    private boolean doEnum(Class<?> tipo, Method metodo) {
        if (!tipo.isEnum()) {
            return false;
        }
        return metodo.getName().equals("values") && metodo.getParameterCount() == 0
                || metodo.getName().equals("valueOf") && metodo.getParameterCount() == 1
                        && metodo.getParameterTypes()[0] == String.class;
    }
}
