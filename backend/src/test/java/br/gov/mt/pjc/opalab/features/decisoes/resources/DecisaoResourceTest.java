package br.gov.mt.pjc.opalab.features.decisoes.resources;

import br.gov.mt.pjc.opalab.apoio.LabTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@QuarkusTest
class DecisaoResourceTest {

    @BeforeEach
    void aguardar() {
        LabTeste.aguardarLabPronto();
    }

    @AfterEach
    void desligarMascara() {
        given().contentType(ContentType.JSON).body(Map.of("ativo", false)).put("/v1/decisoes/mascaramento");
    }

    private static String decidirComSegredos() {
        return given().contentType(ContentType.JSON)
                .body(Map.of("usuario", "carla", "metodo", "GET", "caminho", "/pedidos/101", "senha", "s3cr3ta-longa", "cartao", "4111111111111111"))
                .post("/v1/api/decisao").then().statusCode(200).extract().path("dados.decisionId");
    }

    /** O OPA envia os logs em lotes (5 a 10 s): espera a decisão chegar ao receptor. */
    private static Map<String, Object> aguardarDecisao(String id) {
        return LabTeste.aguardar("o decision log " + id, Duration.ofSeconds(30), () -> {
            JsonPath lista = given().get("/v1/decisoes").jsonPath();
            return lista.<Map<String, Object>>getList("dados.decisoes").stream()
                    .filter(d -> id.equals(d.get("decisionId"))).findFirst().orElse(null);
        }, d -> d != null);
    }

    @Test
    @SuppressWarnings("unchecked")
    void decisionLogChegaComDecisionIdESoMascaradoQuandoAMascaraEstaLigada() {
        String semMascara = decidirComSegredos();
        Map<String, Object> aberto = aguardarDecisao(semMascara);
        assertEquals("lab/api/decisao", aberto.get("caminho"));
        assertNotNull(((Map<String, Object>) aberto.get("revisoes")).get("lab"), "o log diz qual revisão do bundle estava ativa");
        assertEquals("s3cr3ta-longa", ((Map<String, Object>) aberto.get("input")).get("senha"));

        given().contentType(ContentType.JSON).body(Map.of("ativo", true)).put("/v1/decisoes/mascaramento").then().statusCode(200);
        String comMascara = decidirComSegredos();
        Map<String, Object> mascarado = aguardarDecisao(comMascara);
        Map<String, Object> input = (Map<String, Object>) mascarado.get("input");
        assertNull(input.get("senha"));
        assertNull(input.get("cartao"));
        assertEquals("carla", ((Map<String, Object>) input.get("usuario")).get("nome"));
        assertEquals(List.of("/input/cartao", "/input/senha"), ((List<String>) mascarado.get("removidos")).stream().sorted().toList());
    }

    @Test
    void leiturasInternasNaoViramDecisionLog() {
        given().get("/v1/sistema/saude").then().statusCode(200);
        String marcador = decidirComSegredos();
        aguardarDecisao(marcador);
        List<String> caminhos = given().get("/v1/decisoes").jsonPath().getList("dados.decisoes.caminho", String.class);
        assertEquals(0, caminhos.stream().filter("lab/config"::equals).count(), "system.log.drop descarta as leituras de saúde");
    }
}
