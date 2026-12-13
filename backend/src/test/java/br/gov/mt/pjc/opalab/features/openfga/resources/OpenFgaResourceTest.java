package br.gov.mt.pjc.opalab.features.openfga.resources;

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
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class OpenFgaResourceTest {

    private static final Map<String, String> CARLA_FINANCEIRO = Map.of("user", "user:carla", "relation", "viewer", "object", "folder:financeiro");

    @BeforeEach
    void aguardar() {
        LabTeste.aguardarLabPronto();
    }

    @AfterEach
    void limpar() {
        given().contentType(ContentType.JSON).body(CARLA_FINANCEIRO).post("/v1/openfga/tuplas/remover");
    }

    private static boolean check(String usuario, String relacao, String objeto) {
        return given().contentType(ContentType.JSON).body(Map.of("user", usuario, "relation", relacao, "object", objeto))
                .post("/v1/openfga/check").then().statusCode(200).extract().path("dados.permitido");
    }

    @Test
    void permissaoHerdadaDaPastaPaiEListagens() {
        org.junit.jupiter.api.Assertions.assertTrue(check("user:ana", "viewer", "document:balanco"), "dona de loja → editor de financeiro → viewer de balanco");
        org.junit.jupiter.api.Assertions.assertFalse(check("user:carla", "viewer", "document:balanco"));

        given().contentType(ContentType.JSON).body(CARLA_FINANCEIRO).when().post("/v1/openfga/tuplas").then()
                .statusCode(200)
                .body("dados.tuplas.size()", equalTo(8))
                .body("chamadas[0].cli", containsString("tuple write"));
        org.junit.jupiter.api.Assertions.assertTrue(check("user:carla", "viewer", "document:balanco"), "viewer da pasta pai vê o documento");

        given().contentType(ContentType.JSON).body(Map.of("user", "user:carla", "relation", "viewer", "type", "document"))
                .when().post("/v1/openfga/list-objects").then()
                .statusCode(200)
                .body("dados.itens", equalTo(List.of("document:balanco", "document:catalogo")))
                .body("chamadas[-1].cli", startsWith("docker run --rm --network opa-lab_default openfga/cli:v0.9.0 query list-objects"));

        given().contentType(ContentType.JSON).body(Map.of("object", "document:relatorio", "relation", "viewer", "userType", "user"))
                .when().post("/v1/openfga/list-users").then()
                .statusCode(200)
                .body("dados.itens", equalTo(List.of("user:ana", "user:bruno")));

        given().contentType(ContentType.JSON).body(Map.of("relation", "viewer", "object", "document:balanco"))
                .when().post("/v1/openfga/expand").then()
                .statusCode(200)
                .body("dados.linhas[0]", equalTo("document:balanco#viewer"))
                .body("dados.linhas", hasItem(containsString("diretos: user:carla")))
                .body("dados.linhas", hasItem(containsString("diretos: user:ana")));
    }

    @Test
    void relacaoInexistenteVoltaComAMensagemDoOpenFga() {
        given().contentType(ContentType.JSON).body(Map.of("user", "user:carla", "relation", "dono", "object", "document:balanco"))
                .when().post("/v1/openfga/tuplas").then()
                .statusCode(400)
                .body("mensagem", containsString("relation 'document#dono' not found"));
    }
}
