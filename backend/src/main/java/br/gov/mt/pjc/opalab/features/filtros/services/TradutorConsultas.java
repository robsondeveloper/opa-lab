package br.gov.mt.pjc.opalab.features.filtros.services;

import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Tradutor (de propósito pequeno) das consultas residuais da Compile API para SQL. Cada consulta é um
 * AND de expressões; as consultas entre si são OR. {@code [[]]} (uma consulta vazia) = tudo é
 * permitido; nenhuma consulta = nada é permitido.
 *
 * <p>Cobre {@code eq, neq, gt, gte, lt, lte} entre {@code input.pedido.<campo>} e uma constante,
 * {@code internal.member_2} ({@code campo in {...}}) e {@code negated} (not). O resto lança
 * {@link NaoSuportadoException}: o SQL nativo do OPA ({@code /v1/compile/...}) cobre mais casos.
 */
public final class TradutorConsultas {

    private static final Map<String, String> OPERADORES = Map.of(
            "eq", "=", "equal", "=", "neq", "<>", "gt", ">", "gte", ">=", "lt", "<", "lte", "<=");
    private static final Map<String, String> INVERSOS = Map.of(
            ">", "<", ">=", "<=", "<", ">", "<=", ">=", "=", "=", "<>", "<>");

    private TradutorConsultas() {
    }

    /** Uma comparação traduzida: coluna, operador SQL, valores (vários só no IN) e se é negada. */
    public record Condicao(String campo, String operador, List<JsonNode> valores, boolean negada) {

        public String sql(String tabela) {
            String coluna = tabela + "." + campo;
            String texto;
            if ("IN".equals(operador)) {
                List<String> itens = valores.stream().map(TradutorConsultas::literal).toList();
                texto = coluna + " IN (" + String.join(", ", itens) + ")";
            } else if (valores.getFirst().isNull()) {
                texto = coluna + ("=".equals(operador) ? " IS NULL" : " IS NOT NULL");
            } else {
                texto = coluna + " " + operador + " " + literal(valores.getFirst());
            }
            return negada ? "NOT (" + texto + ")" : texto;
        }

        /** Aplica a condição a um pedido em memória (para conferir com as decisões individuais). */
        public boolean aceita(JsonNode pedido) {
            JsonNode atual = pedido.path(campo);
            boolean resultado = switch (operador) {
                case "IN" -> valores.stream().anyMatch(v -> iguais(atual, v));
                case "=" -> iguais(atual, valores.getFirst());
                case "<>" -> !atual.isMissingNode() && !iguais(atual, valores.getFirst());
                default -> comparar(atual, valores.getFirst(), operador);
            };
            return negada != resultado;
        }
    }

    /** Consultas → lista de conjunções (List&lt;List&lt;Condicao&gt;&gt;). */
    public static List<List<Condicao>> traduzir(JsonNode consultas) {
        List<List<Condicao>> resultado = new ArrayList<>();
        for (JsonNode consulta : consultas.values()) {
            List<Condicao> conjuncao = new ArrayList<>();
            for (JsonNode expressao : consulta.values()) {
                conjuncao.add(condicao(expressao));
            }
            resultado.add(conjuncao);
        }
        return resultado;
    }

    /** "WHERE (a = 'x') OR (b = 'y' AND c > 1)"; tudo → "WHERE TRUE"; nada → "WHERE FALSE". */
    public static String where(List<List<Condicao>> consultas, String tabela) {
        if (consultas.isEmpty()) {
            return "WHERE FALSE";
        }
        List<String> partes = new ArrayList<>();
        for (List<Condicao> conjuncao : consultas) {
            if (conjuncao.isEmpty()) {
                return "WHERE TRUE";
            }
            partes.add("(" + String.join(" AND ", conjuncao.stream().map(c -> c.sql(tabela)).toList()) + ")");
        }
        return "WHERE " + String.join(" OR ", partes);
    }

    public static boolean aceita(List<List<Condicao>> consultas, JsonNode pedido) {
        return consultas.stream().anyMatch(conjuncao -> conjuncao.stream().allMatch(c -> c.aceita(pedido)));
    }

    /** Expressão em texto Rego-like, para mostrar as consultas residuais legíveis. */
    public static String legivel(JsonNode expressao) {
        JsonNode termos = expressao.path("terms");
        String texto;
        if (termos.isArray() && termos.size() == 3) {
            String funcao = termo(termos.get(0));
            String operador = switch (funcao) {
                case "eq", "equal" -> "=";
                case "neq" -> "!=";
                case "gt" -> ">";
                case "gte" -> ">=";
                case "lt" -> "<";
                case "lte" -> "<=";
                case "internal.member_2" -> "in";
                default -> null;
            };
            texto = operador == null
                    ? funcao + "(" + termo(termos.get(1)) + ", " + termo(termos.get(2)) + ")"
                    : termo(termos.get(1)) + " " + operador + " " + termo(termos.get(2));
        } else if (termos.isArray()) {
            List<String> partes = new ArrayList<>();
            for (int i = 1; i < termos.size(); i++) {
                partes.add(termo(termos.get(i)));
            }
            texto = termo(termos.get(0)) + "(" + String.join(", ", partes) + ")";
        } else {
            texto = termo(termos);
        }
        return expressao.path("negated").asBoolean(false) ? "not " + texto : texto;
    }

    private static Condicao condicao(JsonNode expressao) {
        JsonNode termos = expressao.path("terms");
        boolean negada = expressao.path("negated").asBoolean(false);
        if (!termos.isArray() || termos.size() != 3) {
            throw new NaoSuportadoException(legivel(expressao));
        }
        String funcao = termo(termos.get(0));
        JsonNode esquerda = termos.get(1);
        JsonNode direita = termos.get(2);
        if ("internal.member_2".equals(funcao)) {
            String campo = campo(esquerda);
            if (campo == null || !("set".equals(tipo(direita)) || "array".equals(tipo(direita)))) {
                throw new NaoSuportadoException(legivel(expressao));
            }
            List<JsonNode> valores = new ArrayList<>();
            for (JsonNode item : direita.path("value").values()) {
                valores.add(constante(item, expressao));
            }
            return new Condicao(campo, "IN", valores, negada);
        }
        String operador = OPERADORES.get(funcao);
        if (operador == null) {
            throw new NaoSuportadoException(legivel(expressao));
        }
        String campo = campo(esquerda);
        if (campo != null) {
            return new Condicao(campo, operador, List.of(constante(direita, expressao)), negada);
        }
        campo = campo(direita);
        if (campo != null) {
            return new Condicao(campo, INVERSOS.get(operador), List.of(constante(esquerda, expressao)), negada);
        }
        throw new NaoSuportadoException(legivel(expressao));
    }

    /** input.pedido.<campo> → "campo"; qualquer outra referência → null. */
    private static String campo(JsonNode termo) {
        if (!"ref".equals(tipo(termo))) {
            return null;
        }
        JsonNode partes = termo.path("value");
        if (partes.size() != 3 || !"input".equals(partes.get(0).path("value").asString())
                || !"pedido".equals(partes.get(1).path("value").asString()) || !"string".equals(tipo(partes.get(2)))) {
            return null;
        }
        String campo = partes.get(2).path("value").asString();
        return campo.matches("[a-z_][a-z0-9_]{0,40}") ? campo : null;
    }

    private static JsonNode constante(JsonNode termo, JsonNode expressao) {
        String tipo = tipo(termo);
        if ("string".equals(tipo) || "number".equals(tipo) || "boolean".equals(tipo) || "null".equals(tipo)) {
            return termo.path("value");
        }
        throw new NaoSuportadoException(legivel(expressao));
    }

    private static String tipo(JsonNode termo) {
        return termo.path("type").asString("");
    }

    /** Termo em texto: refs como input.pedido.dono, strings entre aspas, conjuntos como {…}. */
    static String termo(JsonNode termo) {
        JsonNode valor = termo.path("value");
        return switch (tipo(termo)) {
            case "ref" -> {
                StringBuilder texto = new StringBuilder();
                for (JsonNode parte : valor.values()) {
                    if ("var".equals(tipo(parte))) {
                        texto.append(texto.isEmpty() ? "" : ".").append(parte.path("value").asString());
                    } else if ("string".equals(tipo(parte)) && parte.path("value").asString().matches("[a-zA-Z_][a-zA-Z0-9_]*")) {
                        texto.append(".").append(parte.path("value").asString());
                    } else {
                        texto.append("[").append(termo(parte)).append("]");
                    }
                }
                yield texto.toString();
            }
            case "string" -> valor.toString();
            case "var" -> valor.asString();
            case "set", "array" -> {
                List<String> itens = new ArrayList<>();
                valor.values().forEach(item -> itens.add(termo(item)));
                yield ("set".equals(tipo(termo)) ? "{" : "[") + String.join(", ", itens) + ("set".equals(tipo(termo)) ? "}" : "]");
            }
            default -> valor.toString();
        };
    }

    static String literal(JsonNode valor) {
        if (valor.isString()) {
            return "'" + valor.asString().replace("'", "''") + "'";
        }
        if (valor.isBoolean()) {
            return valor.asBoolean() ? "TRUE" : "FALSE";
        }
        return valor.isNull() ? "NULL" : valor.toString();
    }

    private static boolean iguais(JsonNode atual, JsonNode esperado) {
        if (atual.isNumber() && esperado.isNumber()) {
            return atual.decimalValue().compareTo(esperado.decimalValue()) == 0;
        }
        if (atual.isMissingNode()) {
            return esperado.isNull();
        }
        return Objects.equals(atual, esperado);
    }

    private static boolean comparar(JsonNode atual, JsonNode esperado, String operador) {
        int ordem;
        if (atual.isNumber() && esperado.isNumber()) {
            ordem = atual.decimalValue().compareTo(esperado.decimalValue());
        } else if (atual.isString() && esperado.isString()) {
            ordem = atual.asString().compareTo(esperado.asString());
        } else {
            return false;
        }
        return switch (operador) {
            case ">" -> ordem > 0;
            case ">=" -> ordem >= 0;
            case "<" -> ordem < 0;
            default -> ordem <= 0;
        };
    }

    /** Uma expressão residual que o tradutor do lab não sabe converter. */
    public static class NaoSuportadoException extends RuntimeException {
        public NaoSuportadoException(String expressao) {
            super("O tradutor do lab não sabe converter \"" + expressao + "\" (ele cobre =, !=, <, >, in e not "
                    + "sobre input.pedido.<campo>). O SQL nativo do OPA ao lado cobre mais casos.");
        }
    }
}
