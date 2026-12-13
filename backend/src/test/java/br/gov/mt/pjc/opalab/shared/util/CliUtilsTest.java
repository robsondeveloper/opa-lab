package br.gov.mt.pjc.opalab.shared.util;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CliUtilsTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void deveMontarCurlComCorpoJsonEntreAspasSimples() {
        assertEquals("curl -s -X POST http://localhost:28181/v1/data/lab/api/decisao -H \"Content-Type: application/json\" -d '{\"input\":{\"nome\":\"d'\\''ávila\"}}'",
                CliUtils.curl("POST", "http://localhost:28181/v1/data/lab/api/decisao", List.of(),
                        json.readTree("{\"input\":{\"nome\":\"d'ávila\"}}")));
    }

    @Test
    void deveDelimitarUrlComQueryString() {
        assertEquals("curl -s 'http://localhost:28181/v1/data/lab?pretty=true'",
                CliUtils.curl("GET", "http://localhost:28181/v1/data/lab?pretty=true", List.of(), null));
    }

    @Test
    void deveMandarRegoComQuebrasDeLinhaNoFormatoAnsiC() {
        assertEquals("curl -s -X PUT http://localhost:28181/v1/policies/lab-rego -H \"Content-Type: text/plain\" "
                        + "--data-binary $'package lab.rego\\n\\nallow if input.x == \\'a\\'\\n'",
                CliUtils.curlTexto("PUT", "http://localhost:28181/v1/policies/lab-rego", "text/plain",
                        "package lab.rego\n\nallow if input.x == 'a'\n"));
    }

    @Test
    void deveMontarCliDoOpenFgaNaRedeDoCompose() {
        assertEquals("docker run --rm --network opa-lab_default openfga/cli:v0.9.0 query check --store-id 01ABC "
                        + "user:carla viewer document:balanco --api-url http://openfga:38082",
                CliUtils.fga("query", "check", "--store-id", "01ABC", "user:carla", "viewer", "document:balanco"));
    }

    @Test
    void deveMontarOpaPeloDocker() {
        assertEquals("docker run --rm -v \"$PWD:/w\" -w /w openpolicyagent/opa:1.23.2 test -v bundle",
                CliUtils.opaDocker("-v \"$PWD:/w\" -w /w", "test -v bundle"));
    }

    @Test
    void deveDelimitarSoQuandoPrecisa() {
        assertEquals("data.lab.rego.allow", CliUtils.delimitar("data.lab.rego.allow"));
        assertEquals("'a b'", CliUtils.delimitar("a b"));
        assertEquals("'{store}'", CliUtils.delimitar("{store}"));
        assertEquals("''", CliUtils.delimitar(""));
    }
}
