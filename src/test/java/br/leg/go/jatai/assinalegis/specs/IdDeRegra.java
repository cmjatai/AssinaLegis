package br.leg.go.jatai.assinalegis.specs;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Value Object: o ID de uma regra ({@code PREFIXO-003}) ou de um risco ({@code PREFIXO-SEG-003}).
 *
 * @param prefixo sem o {@code -SEG}: a regra e o risco da mesma spec têm o mesmo prefixo
 * @param numero  os três algarismos
 */
record IdDeRegra(String prefixo, boolean risco, String numero) {

    /** Prefixo dos exemplos do README e das skills. Nenhuma spec o usa. */
    static final String PREFIXO_RESERVADO = "PREFIXO";

    /** O ID dentro de um texto: grupo 1, o prefixo com o {@code -SEG}, se houver; grupo 2, o número. */
    static final String EXPRESSAO = "([A-Z][A-Z0-9]*(?:-[A-Z][A-Z0-9]*)*)-(\\d{3})";

    private static final Pattern PADRAO = Pattern.compile(EXPRESSAO);
    private static final String MARCA_DE_RISCO = "-SEG";

    static Optional<IdDeRegra> de(String texto) {
        Matcher id = PADRAO.matcher(texto);
        return id.matches() ? Optional.of(de(id.group(1), id.group(2))) : Optional.empty();
    }

    /** Monta o ID a partir dos grupos de {@link #EXPRESSAO}. */
    static IdDeRegra de(String prefixoComMarca, String numero) {
        boolean risco = prefixoComMarca.endsWith(MARCA_DE_RISCO);
        String prefixo = risco
                ? prefixoComMarca.substring(0, prefixoComMarca.length() - MARCA_DE_RISCO.length())
                : prefixoComMarca;
        return new IdDeRegra(prefixo, risco, numero);
    }

    /** O ID de mesmo prefixo e outro número: é o que a abreviação {@code PREFIXO-003 a 006} cita. */
    IdDeRegra comNumero(String outroNumero) {
        return new IdDeRegra(prefixo, risco, outroNumero);
    }

    @Override
    public String toString() {
        return prefixo + (risco ? MARCA_DE_RISCO : "") + "-" + numero;
    }
}
