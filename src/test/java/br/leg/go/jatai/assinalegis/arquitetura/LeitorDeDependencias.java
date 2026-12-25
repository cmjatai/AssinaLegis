package br.leg.go.jatai.assinalegis.arquitetura;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.List;
import java.util.spi.ToolProvider;

/** Adapter do {@code jdeps}: as dependências entre classes compiladas de uma pasta. */
class LeitorDeDependencias {

    private final ToolProvider jdeps;

    LeitorDeDependencias(ToolProvider jdeps) {
        this.jdeps = jdeps;
    }

    List<Dependencia> ler(Path pasta) {
        StringWriter saida = new StringWriter();
        StringWriter erros = new StringWriter();
        int codigo;
        try (PrintWriter out = new PrintWriter(saida); PrintWriter err = new PrintWriter(erros)) {
            codigo = jdeps.run(out, err, "-verbose:class", "-filter:none", pasta.toString());
        }
        if (codigo != 0) {
            throw new IllegalStateException("jdeps terminou com " + codigo + ": " + erros + saida);
        }
        // Só as linhas recuadas são de classe; as demais resumem pacotes e módulos.
        return saida.toString().lines()
                .filter(linha -> linha.startsWith(" ") && linha.contains(" -> "))
                .map(linha -> linha.strip().split("\\s+"))
                .map(partes -> new Dependencia(partes[0], partes[2]))
                .toList();
    }
}
