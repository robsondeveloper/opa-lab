package br.gov.mt.pjc.opalab.shared.util;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MascaraUtilsTest {

    private static final String JWT = "eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiJjYXJsYSJ9.c2lnbmF0dXJh";
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void deveMostrarSoOsQuatroPrimeirosCaracteresDeValoresLongos() {
        assertEquals("s3cr••••", MascaraUtils.mascarar("s3cr3ta-longa"));
        assertEquals("••••", MascaraUtils.mascarar("s3cr3ta"), "valor curto: mostrar 4 caracteres revelaria quase tudo");
    }

    @Test
    void deveMascararCamposSensiveisEJwtsNoJson() {
        JsonNode original = json.readTree("{\"input\":{\"senha\":\"s3cr3ta\",\"cartao\":\"4111111111111111\","
                + "\"authorization\":\"Bearer " + JWT + "\",\"usuario\":\"carla\",\"token\":\"" + JWT + "\"}}");
        JsonNode mascarado = MascaraUtils.mascarar(original);
        assertEquals("••••", mascarado.at("/input/senha").asString());
        assertEquals("4111••••", mascarado.at("/input/cartao").asString());
        assertEquals("Bearer eyJh••••", mascarado.at("/input/authorization").asString());
        assertEquals("eyJh••••", mascarado.at("/input/token").asString());
        assertEquals("carla", mascarado.at("/input/usuario").asString());
        assertEquals("s3cr3ta", original.at("/input/senha").asString(), "o original não pode mudar");
    }

    @Test
    void deveMascararSoOsJwtsQuandoOResto() {
        JsonNode mascarado = MascaraUtils.mascararSoJwts(json.readTree("{\"senha\":\"s3cr3ta\",\"t\":\"" + JWT + "\"}"));
        assertEquals("s3cr3ta", mascarado.path("senha").asString(), "a senha fica: o decision log é que decide mascarar");
        assertEquals("eyJh••••", mascarado.path("t").asString());
    }

    @Test
    void deveTruncarTextosLongos() {
        String truncado = MascaraUtils.truncar("x".repeat(5000));
        assertTrue(truncado.length() < 4100);
        assertTrue(truncado.startsWith("x".repeat(4000)));
    }
}
