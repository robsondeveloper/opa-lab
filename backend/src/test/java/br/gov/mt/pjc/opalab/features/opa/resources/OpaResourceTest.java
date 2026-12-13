package br.gov.mt.pjc.opalab.features.opa.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class OpaResourceTest {

    @Test
    void bundleUsaEtagE304() {
        String etag = given().get("/v1/opa/bundles/lab.tar.gz").then()
                .statusCode(200)
                .header("ETag", notNullValue())
                .extract().header("ETag");
        given().header("If-None-Match", etag).get("/v1/opa/bundles/lab.tar.gz").then().statusCode(304);
    }

    @Test
    void receptorAceitaLoteGzipDeDecisionLogs() throws Exception {
        String lote = "[{\"decision_id\":\"teste-receptor-1\",\"path\":\"lab/api/decisao\",\"input\":{\"usuario\":\"x\"},"
                + "\"result\":{\"allow\":false},\"timestamp\":\"2026-01-01T10:00:00Z\",\"bundles\":{\"lab\":{\"revision\":\"r9\"}}}]";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
            gzip.write(lote.getBytes(StandardCharsets.UTF_8));
        }
        given().contentType("application/json").header("Content-Encoding", "gzip").body(bytes.toByteArray())
                .when().post("/v1/opa/logs").then().statusCode(204);
        given().get("/v1/decisoes").then()
                .body("dados.decisoes.find { it.decisionId == 'teste-receptor-1' }.revisoes.lab", equalTo("r9"));
    }
}
