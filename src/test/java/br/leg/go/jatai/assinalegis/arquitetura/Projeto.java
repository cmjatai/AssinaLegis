package br.leg.go.jatai.assinalegis.arquitetura;

import java.lang.module.ModuleDescriptor;
import java.util.List;

/** O que as regras conferem. {@code tipos} traz todas as classes compiladas, internas inclusive. */
record Projeto(List<Class<?>> tipos, List<Dependencia> dependencias, List<Fonte> fontes, List<Tela> telas,
        ModuleDescriptor modulo) {

    static Projeto vazio() {
        return new Projeto(List.of(), List.of(), List.of(), List.of(), null);
    }

    Projeto comTipos(List<Class<?>> novos) {
        return new Projeto(novos, dependencias, fontes, telas, modulo);
    }

    Projeto comDependencias(Dependencia... novas) {
        return new Projeto(tipos, List.of(novas), fontes, telas, modulo);
    }

    Projeto comFontes(Fonte... novos) {
        return new Projeto(tipos, dependencias, List.of(novos), telas, modulo);
    }

    Projeto comTelas(Tela... novas) {
        return new Projeto(tipos, dependencias, fontes, List.of(novas), modulo);
    }

    Projeto comModulo(ModuleDescriptor novo) {
        return new Projeto(tipos, dependencias, fontes, telas, novo);
    }
}
