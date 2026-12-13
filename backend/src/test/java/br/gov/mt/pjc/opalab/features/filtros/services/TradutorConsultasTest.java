package br.gov.mt.pjc.opalab.features.filtros.services;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Consultas residuais reais, copiadas de respostas do POST /v1/compile do OPA 1.23. */
class TradutorConsultasTest {

    private static final String REF_DEPTO = "{\"type\":\"ref\",\"value\":[{\"type\":\"var\",\"value\":\"input\"},{\"type\":\"string\",\"value\":\"pedido\"},{\"type\":\"string\",\"value\":\"departamento\"}]}";
    private static final String REF_DONO = "{\"type\":\"ref\",\"value\":[{\"type\":\"var\",\"value\":\"input\"},{\"type\":\"string\",\"value\":\"pedido\"},{\"type\":\"string\",\"value\":\"dono\"}]}";
    private static final String REF_STATUS = "{\"type\":\"ref\",\"value\":[{\"type\":\"var\",\"value\":\"input\"},{\"type\":\"string\",\"value\":\"pedido\"},{\"type\":\"string\",\"value\":\"status\"}]}";
    private static final String REF_VALOR = "{\"type\":\"ref\",\"value\":[{\"type\":\"var\",\"value\":\"input\"},{\"type\":\"string\",\"value\":\"pedido\"},{\"type\":\"string\",\"value\":\"valor\"}]}";

    private final JsonMapper json = JsonMapper.builder().build();

    private static String funcao(String nome) {
        return nome.contains(".")
                ? "{\"type\":\"ref\",\"value\":[{\"type\":\"var\",\"value\":\"" + nome.split("\\.")[0] + "\"},{\"type\":\"string\",\"value\":\"" + nome.split("\\.")[1] + "\"}]}"
                : "{\"type\":\"ref\",\"value\":[{\"type\":\"var\",\"value\":\"" + nome + "\"}]}";
    }

    private static String expressao(String funcao, String a, String b, boolean negada) {
        return "{\"index\":0," + (negada ? "\"negated\":true," : "") + "\"terms\":[" + funcao(funcao) + "," + a + "," + b + "]}";
    }

    @Test
    void deveTraduzirIgualdadeDoVendedor() {
        JsonNode consultas = json.readTree("[[" + expressao("eq", REF_DEPTO, "{\"type\":\"string\",\"value\":\"vendas\"}", false) + "]]");
        var condicoes = TradutorConsultas.traduzir(consultas);
        assertEquals("WHERE (pedidos.departamento = 'vendas')", TradutorConsultas.where(condicoes, "pedidos"));
        assertTrue(TradutorConsultas.aceita(condicoes, json.readTree("{\"departamento\":\"vendas\"}")));
        assertFalse(TradutorConsultas.aceita(condicoes, json.readTree("{\"departamento\":\"gerencia\"}")));
        assertEquals("input.pedido.departamento = \"vendas\"", TradutorConsultas.legivel(consultas.get(0).get(0)));
    }

    @Test
    void deveInverterQuandoAConstanteVemPrimeiro() {
        JsonNode consultas = json.readTree("[[" + expressao("eq", "{\"type\":\"string\",\"value\":\"carla\"}", REF_DONO, false) + "],["
                + expressao("lt", "{\"type\":\"number\",\"value\":100}", REF_VALOR, false) + "]]");
        assertEquals("WHERE (pedidos.dono = 'carla') OR (pedidos.valor > 100)",
                TradutorConsultas.where(TradutorConsultas.traduzir(consultas), "pedidos"));
    }

    @Test
    void deveTraduzirInNotEComparacao() {
        String conjunto = "{\"type\":\"set\",\"value\":[{\"type\":\"string\",\"value\":\"enviado\"},{\"type\":\"string\",\"value\":\"pago\"}]}";
        JsonNode consultas = json.readTree("[["
                + expressao("internal.member_2", REF_STATUS, conjunto, false) + ","
                + expressao("gt", REF_VALOR, "{\"type\":\"number\",\"value\":100}", false) + ","
                + expressao("eq", REF_DONO, "{\"type\":\"string\",\"value\":\"o'neil\"}", true) + "]]");
        var condicoes = TradutorConsultas.traduzir(consultas);
        assertEquals("WHERE (pedidos.status IN ('enviado', 'pago') AND pedidos.valor > 100 AND NOT (pedidos.dono = 'o''neil'))",
                TradutorConsultas.where(condicoes, "pedidos"));
        assertTrue(TradutorConsultas.aceita(condicoes, json.readTree("{\"status\":\"pago\",\"valor\":250.0,\"dono\":\"carla\"}")));
        assertFalse(TradutorConsultas.aceita(condicoes, json.readTree("{\"status\":\"pago\",\"valor\":250,\"dono\":\"o'neil\"}")));
        assertFalse(TradutorConsultas.aceita(condicoes, json.readTree("{\"status\":\"cancelado\",\"valor\":250,\"dono\":\"carla\"}")));
        assertEquals("not input.pedido.dono = \"o'neil\"", TradutorConsultas.legivel(consultas.get(0).get(2)));
        assertEquals("input.pedido.status in {\"enviado\", \"pago\"}", TradutorConsultas.legivel(consultas.get(0).get(0)));
    }

    @Test
    void consultaVaziaPermiteTudoESemConsultaNaoPermiteNada() {
        assertEquals("WHERE TRUE", TradutorConsultas.where(TradutorConsultas.traduzir(json.readTree("[[]]")), "pedidos"));
        assertTrue(TradutorConsultas.aceita(TradutorConsultas.traduzir(json.readTree("[[]]")), json.readTree("{}")));
        assertEquals("WHERE FALSE", TradutorConsultas.where(List.of(), "pedidos"));
        assertFalse(TradutorConsultas.aceita(List.of(), json.readTree("{}")));
    }

    @Test
    void deveRecusarOQueNaoSabeTraduzir() {
        JsonNode consultas = json.readTree("[[" + expressao("startswith", REF_STATUS, "{\"type\":\"string\",\"value\":\"pa\"}", false) + "]]");
        var erro = assertThrows(TradutorConsultas.NaoSuportadoException.class, () -> TradutorConsultas.traduzir(consultas));
        assertTrue(erro.getMessage().contains("startswith(input.pedido.status, \"pa\")"));
    }
}
