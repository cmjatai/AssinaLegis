package br.leg.go.jatai.assinalegis.specs;

/** Os achados da checagem, na ordem da tabela de {@code docs/specs/README.md}. */
enum CodigoDeAchado {
    SPEC_DUP,
    SPEC_FMT,
    SPEC_PREFIXO,
    SPEC_CAB,
    SPEC_IND,
    SPEC_EVID,
    SPEC_SEG,
    TEST_ORFAO,
    TEST_FALTA,
    TEST_STATUS,
    TEST_CAB,
    REF_ORFA,
    REF_RETIRADO;

    /** O código como o README o escreve: {@code SPEC-DUP}. */
    String rotulo() {
        return name().replace('_', '-');
    }
}
