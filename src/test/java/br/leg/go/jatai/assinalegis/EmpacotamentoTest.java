package br.leg.go.jatai.assinalegis;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regras da spec de empacotamento. Lê o que o Maven gerou, a partir da raiz do projeto, a pasta
 * corrente dele.
 */
@DisplayName("Empacotamento")
class EmpacotamentoTest {

    private static final Path DESCRITOR = Path.of("target", "classes", "module-info.class");

    @Test
    @Tag("INF-EMP-028")
    @DisplayName("O módulo não exige java.net.http nem okio")
    void moduloSoExigeOQueOProgramaUsa() throws IOException {
        Set<String> foraDeUso = Set.of("java.net.http", "okio");

        List<String> exigidos = descritor().requires().stream()
                .map(ModuleDescriptor.Requires::name)
                .filter(foraDeUso::contains)
                .sorted()
                .toList();

        assertEquals(List.of(), exigidos, "o módulo só exige o que o programa usa");
    }

    private ModuleDescriptor descritor() throws IOException {
        try (InputStream entrada = Files.newInputStream(DESCRITOR)) {
            return ModuleDescriptor.read(entrada);
        }
    }
}
