package br.leg.go.jatai.assinalegis.specs;

import java.io.IOException;
import java.util.List;

/** Strategy: uma família de achados. */
interface Verificacao {

    List<Achado> verificar(AcervoDeSpecs acervo) throws IOException;
}
