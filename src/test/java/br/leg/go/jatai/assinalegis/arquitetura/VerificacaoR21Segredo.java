package br.leg.go.jatai.assinalegis.arquitetura;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * R21: {@code dominio.Segredo} é {@code AutoCloseable}, não é {@code record}, declara {@code toString}, e
 * nenhum outro método público dele, herdado ou não, devolve {@code String}.
 */
class VerificacaoR21Segredo implements Verificacao {

    @Override
    public List<Violacao> verificar(Projeto projeto) {
        List<Violacao> violacoes = new ArrayList<>();
        for (Class<?> tipo : projeto.tipos()) {
            if (!tipo.getName().equals(NomeDeClasse.RAIZ + ".dominio.Segredo")) {
                continue;
            }
            if (!AutoCloseable.class.isAssignableFrom(tipo)) {
                violacoes.add(violacao(tipo, "AutoCloseable", "Segredo implementa AutoCloseable"));
            }
            if (tipo.isRecord()) {
                violacoes.add(violacao(tipo, "record", "Segredo não é record"));
            }
            if (Arrays.stream(tipo.getDeclaredMethods()).noneMatch(this::ehToString)) {
                violacoes.add(violacao(tipo, "toString", "Segredo declara toString"));
            }
            for (Method metodo : tipo.getMethods()) {
                if (metodo.getDeclaringClass() != Object.class && metodo.getReturnType() == String.class
                        && !ehToString(metodo)) {
                    violacoes.add(violacao(tipo, "método " + metodo.getName(), "método público devolve String"));
                }
            }
        }
        return violacoes;
    }

    private boolean ehToString(Method metodo) {
        return metodo.getName().equals("toString") && metodo.getParameterCount() == 0;
    }

    private Violacao violacao(Class<?> tipo, String dependencia, String motivo) {
        return new Violacao("R21", tipo.getName(), dependencia, motivo);
    }
}
