package br.gov.mt.pjc.opalab.features.dados.resources;

import br.gov.mt.pjc.opalab.apoio.LabTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class DadosResourceTest {

    @BeforeEach
    void aguardar() {
        LabTeste.aguardarLabPronto();
        LabTeste.restaurarDepartamentos();
    }

    @AfterEach
    void restaurar() {
        LabTeste.restaurarDepartamentos();
    }

    private static String fonte(JsonPath comparacao, String fonte) {
        return comparacao.getString("dados.fontes.find { it.fonte == '" + fonte + "' }.valor");
    }

    @Test
    void deveMostrarBaseEVirtualDocuments() {
        given().get("/v1/dados").then()
                .statusCode(200)
                .body("dados.base.departamentos.bruno", equalTo("vendas"))
                .body("dados.bundle.parametros.frete_gratis_acima", equalTo(200))
                .body("dados.virtual.permissoes.cliente", hasItems("GET"));
    }

    @Test
    void pushMudaNaHoraEBundleSoNaProximaRevisao() {
        given().contentType(ContentType.JSON).body(Map.of("departamento", "logistica"))
                .when().put("/v1/dados/departamentos/bruno").then()
                .statusCode(200)
                .body("dados.departamentos.bruno", equalTo("logistica"))
                .body("chamadas[-1].metodo", equalTo("PUT"))
                .body("chamadas[-1].caminho", equalTo("/v1/data/lab/dados/departamentos"));

        JsonPath comparacao = given().contentType(ContentType.JSON).body(Map.of("usuario", "bruno"))
                .post("/v1/dados/comparar").then().statusCode(200).extract().jsonPath();
        assertEquals("logistica", fonte(comparacao, "PUSH"));
        assertEquals("vendas", fonte(comparacao, "BUNDLE"));
        assertEquals("logistica", fonte(comparacao, "HTTP_SEND"));
        // http.send sem cache paga a ida ao serviço de RH (80 ms de propósito)
        float latenciaHttp = comparacao.getFloat("dados.fontes.find { it.fonte == 'HTTP_SEND' }.avaliacaoMs");
        float latenciaPush = comparacao.getFloat("dados.fontes.find { it.fonte == 'PUSH' }.avaliacaoMs");
        assertTrue(latenciaHttp > 50 && latenciaHttp > latenciaPush * 10, "http.send: " + latenciaHttp + " ms, push: " + latenciaPush);
    }

    @Test
    void servicoDeRhRespondeSemEnvelope() {
        given().get("/v1/dados/externos/departamentos").then()
                .statusCode(200)
                .body("ana", equalTo("gerencia"))
                .time(greaterThan(70L));
    }
}
