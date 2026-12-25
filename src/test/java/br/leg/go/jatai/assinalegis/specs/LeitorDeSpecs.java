package br.leg.go.jatai.assinalegis.specs;

import br.leg.go.jatai.assinalegis.specs.Cabecalho.Campo;
import br.leg.go.jatai.assinalegis.specs.Cabecalho.Valor;
import br.leg.go.jatai.assinalegis.specs.Evidencia.EvidenciaDeLinha;
import br.leg.go.jatai.assinalegis.specs.Evidencia.EvidenciaDeSimbolo;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser: transforma o texto de uma spec em {@link Spec}, pela gramática da seção "Checagem" de
 * {@code docs/specs/README.md}. Não julga: o que está fora do formato é lido como está.
 *
 * <p>Uma entrada é a linha {@code - ID [marcador]} ou {@code | ID [marcador] |}. Nas seções de regras
 * e de riscos, a linha com ID e sem marcador também é entrada, para que a falta dele seja acusada.
 */
class LeitorDeSpecs {

    private static final Set<String> SECOES_DE_ENTRADAS =
            Set.of("Regras", "Requisitos de segurança", "Riscos de segurança");
    private static final String SECAO_DE_DUVIDAS = "Dúvidas";

    /** Mais largo que o ID válido, para alcançar também o escrito errado ou com ênfase. */
    private static final String ID_ESCRITO = "([`*]*[A-Za-z][A-Za-z0-9]*(?:-[A-Za-z0-9]+)*-\\d[A-Za-z0-9]*[`*]*)(?![\\w-])";
    private static final String MARCAS = "\\s*((?:\\[[^\\]]*\\](?!\\()\\s*)*)";
    private static final Pattern ITEM = Pattern.compile("-\\s+" + ID_ESCRITO + MARCAS + "(.*)");
    private static final Pattern LINHA_DE_TABELA = Pattern.compile("\\|\\s*" + ID_ESCRITO + MARCAS + "\\|(.*)");
    private static final Pattern MARCA = Pattern.compile("\\[([^\\]]*)\\]");
    private static final Pattern DUVIDA = Pattern.compile("-\\s+\\**D(\\d+)\\b.*");

    private static final Pattern ROTULO_DE_EVIDENCIA = Pattern.compile("Evidências?:\\s*");
    private static final Pattern A_CRIAR = Pattern.compile("a criar\\b.*");
    private static final Pattern CELULA_A_CRIAR = Pattern.compile(".*\\|\\s*a criar\\s*\\|.*");
    private static final Pattern CITACAO =
            Pattern.compile("`([\\w./-]+)(?:::([\\w$.]+)|:(\\d{1,9})(?:-(\\d{1,9}))?)`");

    Spec ler(Path caminho, String conteudo) {
        List<String> linhas = semBlocosDeCodigo(conteudo.lines().toList());
        List<Regra> regras = new ArrayList<>();
        List<Regra> riscos = new ArrayList<>();
        List<Duvida> duvidas = new ArrayList<>();
        String secao = "";

        for (int i = 0; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (linha.startsWith("## ")) {
                secao = linha.substring(3).strip();
                continue;
            }
            Regra entrada = lerEntrada(linhas, i, SECOES_DE_ENTRADAS.contains(secao));
            if (entrada != null) {
                (entrada.eRisco() ? riscos : regras).add(entrada);
            }
            Matcher duvida = DUVIDA.matcher(linha);
            if (secao.equals(SECAO_DE_DUVIDAS) && duvida.matches()) {
                duvidas.add(new Duvida(Integer.parseInt(duvida.group(1)), i + 1));
            }
        }
        return new Spec(caminho, lerCabecalho(linhas), List.copyOf(regras), List.copyOf(riscos), List.copyOf(duvidas));
    }

    /** Troca por linhas vazias o que está entre cercas, sem mudar a numeração. */
    private List<String> semBlocosDeCodigo(List<String> linhas) {
        List<String> resultado = new ArrayList<>();
        String cerca = null;
        for (String linha : linhas) {
            String texto = linha.strip();
            if (cerca == null && (texto.startsWith("```") || texto.startsWith("~~~"))) {
                cerca = texto.substring(0, 3);
                resultado.add("");
            } else if (cerca != null) {
                cerca = texto.startsWith(cerca) ? null : cerca;
                resultado.add("");
            } else {
                resultado.add(linha);
            }
        }
        return resultado;
    }

    private Cabecalho lerCabecalho(List<String> linhas) {
        Map<Campo, Valor> valores = new EnumMap<>(Campo.class);
        Campo atual = null;
        for (int i = 0; i < linhas.size() && !linhas.get(i).startsWith("## "); i++) {
            String linha = linhas.get(i).strip();
            Campo campo = campoDe(linha);
            if (campo != null) {
                valores.putIfAbsent(campo, new Valor(linha.substring(campo.rotulo().length()).strip(), i + 1));
                atual = campo;
            } else if (linha.isEmpty()) {
                atual = null;
            } else if (atual != null) {
                Valor valor = valores.get(atual);
                valores.put(atual, new Valor((valor.texto() + " " + linha).strip(), valor.linha()));
            }
        }
        return new Cabecalho(valores);
    }

    private Campo campoDe(String linha) {
        for (Campo campo : Campo.values()) {
            if (linha.startsWith(campo.rotulo())) {
                return campo;
            }
        }
        return null;
    }

    /** A entrada que começa na linha, ou {@code null}. */
    private Regra lerEntrada(List<String> linhas, int inicio, boolean marcadorDispensavel) {
        Matcher item = ITEM.matcher(linhas.get(inicio));
        boolean eItem = item.matches();
        Matcher entrada = eItem ? item : LINHA_DE_TABELA.matcher(linhas.get(inicio));
        if (!eItem && !entrada.matches()) {
            return null;
        }
        List<String> marcas = MARCA.matcher(entrada.group(2)).results().map(marca -> marca.group(1).strip()).toList();
        if (marcas.isEmpty() && !marcadorDispensavel) {
            return null;
        }
        String texto = eItem ? comContinuacao(entrada.group(3), linhas, inicio) : "|" + entrada.group(3);
        Matcher rotulo = ROTULO_DE_EVIDENCIA.matcher(texto);
        boolean rotulada = rotulo.find();
        String declarado = rotulada ? texto.substring(rotulo.end()) : eItem ? "" : texto;
        boolean aCriar = rotulada
                ? A_CRIAR.matcher(declarado).matches()
                : CELULA_A_CRIAR.matcher(declarado).matches();
        return new Regra(entrada.group(1), marcas, texto.strip(), lerEvidencias(declarado), aCriar, inicio + 1);
    }

    /** Junta à linha da entrada as linhas indentadas que a seguem. */
    private String comContinuacao(String primeira, List<String> linhas, int inicio) {
        StringBuilder texto = new StringBuilder(primeira);
        for (int i = inicio + 1; i < linhas.size(); i++) {
            String linha = linhas.get(i);
            if (!linha.isBlank() && !Character.isWhitespace(linha.charAt(0))) {
                break;
            }
            if (!linha.isBlank()) {
                texto.append(' ').append(linha.strip());
            }
        }
        return texto.toString();
    }

    private List<Evidencia> lerEvidencias(String declarado) {
        return CITACAO.matcher(declarado).results().<Evidencia>map(citacao -> {
            Path arquivo = Path.of(citacao.group(1));
            if (citacao.group(2) != null) {
                return new EvidenciaDeSimbolo(arquivo, citacao.group(2));
            }
            int primeira = Integer.parseInt(citacao.group(3));
            int ultima = citacao.group(4) == null ? primeira : Integer.parseInt(citacao.group(4));
            return new EvidenciaDeLinha(arquivo, primeira, ultima);
        }).toList();
    }
}
