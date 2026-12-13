package br.gov.mt.pjc.opalab.features.console.resources;

import br.gov.mt.pjc.opalab.apoio.LabTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

@QuarkusTest
class ConsoleResourceTest {

    @BeforeEach
    void aguardar() {
        LabTeste.aguardarLabPronto();
    }

    private static io.restassured.response.ValidatableResponse chamar(String alvo, String metodo, String caminho, String corpo) {
        Map<String, Object> pedido = new HashMap<>(Map.of("alvo", alvo, "metodo", metodo, "caminho", caminho));
        if (corpo != null) {
            pedido.put("corpo", corpo);
        }
        return given().contentType(ContentType.JSON).body(pedido).when().post("/v1/console").then();
    }

    @Test
    void deveChamarOOpaEOOpenFga() {
        chamar("OPA", "GET", "/v1/data/lab/dados/horario?pretty=true", null).statusCode(200)
                .body("dados.status", equalTo(200))
                .body("dados.resposta.result.inicio", equalTo(8))
                .body("chamadas[0].cli", equalTo("curl -s 'http://localhost:28181/v1/data/lab/dados/horario?pretty=true'"));

        chamar("OPA", "PUT", "/v1/policies/teste-console", "package teste.console\n\nallow := true\n").statusCode(200)
                .body("dados.status", equalTo(200))
                .body("chamadas[0].cli", containsString("--data-binary $'package teste.console"));
        chamar("OPA", "DELETE", "/v1/policies/teste-console", null).statusCode(200).body("dados.status", equalTo(200));

        // O OPA protege as raízes do bundle: a resposta de erro vem crua, com status
        chamar("OPA", "PUT", "/v1/data/lab/bundle/x", "{\"a\": 1}").statusCode(200)
                .body("dados.status", equalTo(400))
                .body("dados.erro", containsString("owned by bundle"));

        chamar("OPENFGA", "GET", "/stores/{store}/authorization-models?page_size=1", null).statusCode(200)
                .body("dados.status", equalTo(200))
                .body("chamadas[-1].caminho", not(containsString("{store}")));
    }

    @Test
    void deveBloquearOQueDestruiriaOLab() {
        chamar("OPA", "DELETE", "/v1/data", null).statusCode(400).body("mensagem", containsString("documento data inteiro"));
        chamar("OPA", "PUT", "/v1/data?x=1", "{}").statusCode(400);
        chamar("OPA", "DELETE", "/v1/policies/outra", null).statusCode(400).body("mensagem", containsString("lab- ou teste-"));
        chamar("OPENFGA", "DELETE", "/stores/{store}", null).statusCode(400).body("mensagem", containsString("Recriar"));
        chamar("OPENFGA", "GET", "/v1/data", null).statusCode(400);
        chamar("OPA", "GET", "/v1/../q/health", null).statusCode(400);
    }
}
