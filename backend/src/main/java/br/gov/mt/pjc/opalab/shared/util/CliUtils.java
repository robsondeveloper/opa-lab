package br.gov.mt.pjc.opalab.shared.util;

import br.gov.mt.pjc.opalab.shared.constants.Lab;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Monta a linha de comando equivalente a uma chamada, com endereços do HOST para o aluno colar e repetir:
 *
 * <ul>
 *   <li>REST do OPA → {@code curl} em {@code localhost:28181};</li>
 *   <li>REST do OpenFGA → CLI {@code fga} pela imagem {@code openfga/cli} na rede do compose;</li>
 *   <li>binário {@code opa} → {@code docker run ... openpolicyagent/opa:<tag> ...}.</li>
 * </ul>
 *
 * Valores sensíveis saem mascarados, como no resto do terminal.
 */
public final class CliUtils {

    private CliUtils() {
    }

    /** "curl -s [-X METODO] <url> [-H ...] [-d 'json']" para chamadas com corpo JSON ou sem corpo. */
    public static String curl(String metodo, String url, List<String> cabecalhos, JsonNode corpoJson) {
        StringBuilder linha = new StringBuilder("curl -s");
        if (!"GET".equals(metodo)) {
            linha.append(" -X ").append(metodo);
        }
        linha.append(' ').append(delimitarUrl(MascaraUtils.mascararUrl(url)));
        cabecalhos.forEach(cabecalho -> linha.append(" -H ").append(delimitarDuplo(cabecalho)));
        if (corpoJson != null && !corpoJson.isMissingNode()) {
            linha.append(" -H \"Content-Type: application/json\" -d ")
                    .append(delimitar(MascaraUtils.mascarar(corpoJson).toString()));
        }
        return linha.toString();
    }

    /**
     * "curl -s -X PUT <url> -H 'Content-Type: text/plain' --data-binary $'...'" para corpos de texto com
     * várias linhas (uma política Rego). O {@code $'...'} do bash/zsh preserva as quebras de linha.
     */
    public static String curlTexto(String metodo, String url, String tipoConteudo, String texto) {
        return "curl -s -X " + metodo + " " + delimitarUrl(url) + " -H " + delimitarDuplo("Content-Type: " + tipoConteudo)
                + " --data-binary " + ansiC(texto);
    }

    /** CLI do OpenFGA: "docker run --rm --network opa-lab_default openfga/cli:v0.9.0 <args> --api-url http://openfga:38082". */
    public static String fga(String... argumentos) {
        List<String> partes = new ArrayList<>();
        partes.add(Lab.FGA);
        for (String argumento : argumentos) {
            partes.add(argumento.startsWith("--") ? argumento : delimitar(argumento));
        }
        partes.add("--api-url " + Lab.FGA_API_URL);
        return String.join(" ", partes);
    }

    /** "docker run --rm -v ... openpolicyagent/opa:<tag> <args>". */
    public static String opaDocker(String volumes, String argumentos) {
        return "docker run --rm " + (volumes == null || volumes.isBlank() ? "" : volumes + " ") + Lab.IMAGEM_OPA + " " + argumentos;
    }

    /** Baixa o espaço de trabalho do bundle para ./bundle (para repetir test, check, fmt e build). */
    public static String baixarEspaco() {
        return "mkdir -p bundle && curl -s " + Lab.BACKEND_HOST + "/v1/bundle/espaco.tar.gz | tar xz -C bundle";
    }

    /** Valor como argumento de shell: aspas simples quando há espaço, aspas, $, {, }, ; ou \. */
    public static String delimitar(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "''";
        }
        if (valor.contains("\n")) {
            return ansiC(valor);
        }
        boolean precisa = valor.chars().anyMatch(c -> Character.isWhitespace(c) || c == '"' || c == '\''
                || c == '$' || c == '{' || c == '}' || c == ';' || c == '\\' || c == '&' || c == '|'
                || c == '<' || c == '>' || c == '(' || c == ')' || c == '*' || c == '?' || c == '[' || c == ']'
                || c == '#' || c == '!' || c == '`');
        if (!precisa) {
            return valor;
        }
        return "'" + valor.replace("'", "'\\''") + "'";
    }

    /** URL entre aspas simples quando tem query string (o ? e o &amp; são especiais no shell). */
    public static String delimitarUrl(String url) {
        return url.contains("?") || url.contains("&") ? "'" + url.replace("'", "'\\''") + "'" : url;
    }

    /** Valor entre aspas duplas (cabeçalhos HTTP: "Content-Type: text/plain"). */
    public static String delimitarDuplo(String valor) {
        return "\"" + valor.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\"";
    }

    /** Texto no formato $'...' do bash/zsh: \n, \t, \\ e \' escapados. */
    public static String ansiC(String texto) {
        StringBuilder saida = new StringBuilder("$'");
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '\\' -> saida.append("\\\\");
                case '\'' -> saida.append("\\'");
                case '\n' -> saida.append("\\n");
                case '\t' -> saida.append("\\t");
                case '\r' -> {
                }
                default -> saida.append(c);
            }
        }
        return saida.append('\'').toString();
    }
}
