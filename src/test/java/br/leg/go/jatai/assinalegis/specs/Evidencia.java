package br.leg.go.jatai.assinalegis.specs;

import java.nio.file.Path;

/** Onde uma regra se prova. "A criar" não é evidência. */
sealed interface Evidencia {

    /** Caminho relativo à raiz do repositório. */
    Path arquivo();

    /** Em arquivo Java: {@code caminho/Arquivo.java::Classe.metodo}. */
    record EvidenciaDeSimbolo(Path arquivo, String simbolo) implements Evidencia {}

    /** Nos demais arquivos: {@code caminho/arquivo.fxml:12} ou {@code pom.xml:255-297}. */
    record EvidenciaDeLinha(Path arquivo, int primeira, int ultima) implements Evidencia {}
}
