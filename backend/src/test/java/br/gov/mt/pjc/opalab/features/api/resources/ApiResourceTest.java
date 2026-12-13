package br.gov.mt.pjc.opalab.features.api.resources;

import br.gov.mt.pjc.opalab.apoio.LabTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class ApiResourceTest {

    @BeforeEach
    void aguardar() {
        LabTeste.aguardarLabPronto();
        LabTeste.restaurarDepartamentos();
    }

    private io.restassured.response.ValidatableResponse decidir(String usuario, String metodo, String caminho, int hora) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("usuario", usuario, "metodo", metodo, "caminho", caminho, "hora", hora))
                .when().post("/v1/api/decisao").then().statusCode(200);
    }

    @Test
    void deveMostrarOCenarioDaLoja() {
        given().get("/v1/api/cenario").then()
                .statusCode(200)
                .body("dados.personas.usuario", hasItems("ana", "bruno", "carla"))
                .body("dados.pedidos", hasSize(8))
                .body("dados.horario.inicio", equalTo(8));
    }

    @Test
    void deveCombinarPapelDonoDepartamentoEHorario() {
        decidir("carla", "GET", "/pedidos/101", 10).body("dados.allow", equalTo(true)).body("dados.motivos", empty())
                .body("dados.decisionId", notNullValue());
        decidir("carla", "GET", "/pedidos/103", 10).body("dados.allow", equalTo(false))
                .body("dados.motivos", hasItem(containsString("dono")));
        decidir("bruno", "DELETE", "/pedidos/101", 20).body("dados.allow", equalTo(false))
                .body("dados.motivos", hasItem(containsString("horário")));
        decidir("bruno", "DELETE", "/pedidos/101", 10).body("dados.allow", equalTo(true));
        decidir("ana", "DELETE", "/pedidos/104", 23).body("dados.allow", equalTo(true));
        decidir("carla", "DELETE", "/pedidos/999", 10).body("dados.allow", equalTo(false))
                .body("dados.motivos", hasItems(containsString("papel"), containsString("não existe")));
    }

    @Test
    void deveMostrarExplicacaoEProveniencia() {
        given().contentType(ContentType.JSON)
                .body(Map.of("usuario", "carla", "metodo", "GET", "caminho", "/pedidos/101", "explicar", true, "proveniencia", true))
                .when().post("/v1/api/decisao").then()
                .statusCode(200)
                .body("dados.explicacao.size()", org.hamcrest.Matchers.greaterThan(10))
                .body("dados.proveniencia.bundles.lab.revision", notNullValue())
                .body("chamadas[0].caminho", containsString("explain=full"));
    }

    @Test
    void deveValidarAEntrada() {
        given().contentType(ContentType.JSON)
                .body(Map.of("usuario", "diego", "metodo", "GET", "caminho", "pedidos", "hora", 30))
                .when().post("/v1/api/decisao").then()
                .statusCode(400);
    }
}
