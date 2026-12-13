package br.gov.mt.pjc.opalab.features.emissor.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class EmissorResourceTest {

    @Test
    void deveEmitirComClaimsNoLayoutDoKeycloakERotacionarMantendoAChaveAnterior() {
        String kidAntes = given().get("/v1/emissor/chaves").then().statusCode(200).extract().path("dados.kidAtual");

        given().contentType(ContentType.JSON).body(Map.of("usuario", "bruno", "papeis", List.of("vendedor"), "departamento", "vendas"))
                .when().post("/v1/emissor/tokens").then()
                .statusCode(200)
                .body("dados.cabecalho.kid", equalTo(kidAntes))
                .body("dados.cabecalho.alg", equalTo("RS256"))
                .body("dados.payload.preferred_username", equalTo("bruno"))
                .body("dados.payload.realm_access.roles", equalTo(List.of("vendedor")))
                .body("dados.payload.aud", equalTo("lab-api"))
                .body("dados.payload.azp", equalTo("lab-spa"))
                .body("chamadas[0].alvo", equalTo("EMISSOR"))
                .body("chamadas[0].cli", startsWith("curl -s -X POST http://localhost:28380/v1/emissor/tokens"));

        String kidDepois = given().contentType(ContentType.JSON).post("/v1/emissor/chaves/rotacionar").then()
                .statusCode(200).body("dados.kidAtual", not(equalTo(kidAntes))).extract().path("dados.kidAtual");

        // A JWKS publica a chave nova e mantém a anterior (tokens já emitidos continuam válidos)
        given().get("/v1/emissor/jwks.json").then()
                .statusCode(200)
                .body("keys.kid", hasItems(kidAntes, kidDepois))
                .body("keys.kty", hasItem("RSA"))
                .body("keys[0].d", org.hamcrest.Matchers.nullValue());
    }
}
