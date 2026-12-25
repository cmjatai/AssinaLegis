package br.leg.go.jatai.assinalegis.specs;

import java.nio.file.Path;

/**
 * Uma citação de ID em código, comentário ou documento.
 *
 * @param arquivo relativo à raiz
 */
record Referencia(IdDeRegra id, Path arquivo, int linha) {}
