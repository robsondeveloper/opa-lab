package br.gov.mt.pjc.opalab.features.rego.resources;

import br.gov.mt.pjc.opalab.apoio.LabTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

@QuarkusTest
class RegoResourceTest {

    private String original;

    @BeforeEach
    void preparar() {
        LabTeste.aguardarLabPronto();
        LabTeste.exigirBinarioOpa();
        original = given().get("/v1/rego/politica").then().statusCode(200).extract().path("dados.original");
    }

    @AfterEach
    void restaurar() {
        given().contentType(ContentType.JSON).body(Map.of("politica", original, "input", Map.of())).post("/v1/rego/avaliar");
    }

    private io.restassured.response.ValidatableResponse avaliar(Object input, String regra) {
        return given().contentType(ContentType.JSON).body(Map.of("politica", original, "input", input, "regra", regra))
                .when().post("/v1/rego/avaliar").then();
    }

    @Test
    void devePermitirONegarEIndicarIndefinidoPelosDoisCaminhos() {
        avaliar(Map.of("usuario", Map.of("papel", "vendedor"), "acao", "ler"), "allow")
                .statusCode(200)
                .body("dados.estado", equalTo("PERMITIDO"))
                .body("dados.cli.estado", equalTo("PERMITIDO"))
                .body("dados.iguais", equalTo(true))
                .body("dados.explicacao.size()", not(equalTo(0)))
                .body("chamadas.alvo", hasItems("OPA", "PROCESSO"))
                .body("chamadas[0].metodo", equalTo("PUT"))
                .body("chamadas[0].caminho", equalTo("/v1/policies/lab-rego"));

        avaliar(Map.of("usuario", Map.of("papel", "cliente"), "acao", "ler"), "allow")
                .statusCode(200)
                .body("dados.estado", equalTo("NEGADO"))
                .body("dados.cli.estado", equalTo("NEGADO"));

        // estoque_ok não tem default: sem regra que case, a resposta não tem result
        Map<String, Object> semEstoque = Map.of("pedido", Map.of("itens", List.of(Map.of("sku", "caneca", "quantidade", 1, "disponivel", 0))));
        avaliar(semEstoque, "estoque_ok")
                .statusCode(200)
                .body("dados.estado", equalTo("INDEFINIDO"))
                .body("dados.resultado", nullValue())
                .body("dados.cli.estado", equalTo("INDEFINIDO"))
                .body("dados.iguais", equalTo(true));

        avaliar(semEstoque, "sem_estoque")
                .statusCode(200)
                .body("dados.estado", equalTo("VALOR"))
                .body("dados.resultado", equalTo(List.of("caneca")));
    }

    @Test
    void deveMostrarErroDeSintaxeComLinhaEColuna() {
        given().contentType(ContentType.JSON)
                .body(Map.of("politica", "package lab.rego\n\nallow if {\n  input.x ==\n}\n", "input", Map.of()))
                .when().post("/v1/rego/avaliar").then()
                .statusCode(400)
                .body("mensagem", containsString("rego_parse_error"))
                .body("mensagem", containsString("linha 5"))
                .body("chamadas[0].status", equalTo(400));
    }

    @Test
    void deveExigirOPacoteDoModulo() {
        given().contentType(ContentType.JSON)
                .body(Map.of("politica", "package outro\n\nallow := true\n", "input", Map.of()))
                .when().post("/v1/rego/avaliar").then()
                .statusCode(400)
                .body("mensagem", containsString("package lab.rego"));
    }
}
