package br.leg.go.jatai.assinalegis.specs;

import java.nio.file.Path;

/**
 * Uma ligação {@code @Tag("<ID>")} entre teste e regra.
 *
 * @param classe  a classe marcada, ou a do método marcado
 * @param arquivo o arquivo-fonte, relativo à raiz
 */
record MarcaDeTeste(IdDeRegra id, String classe, Path arquivo) {}
