package br.gov.mt.pjc.opalab.features.testes.resources;

import br.gov.mt.pjc.opalab.apoio.LabTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

@QuarkusTest
class TestesResourceTest {

    @BeforeEach
    void preparar() {
        LabTeste.aguardarLabPronto();
        LabTeste.exigirBinarioOpa();
    }

    @AfterEach
    void restaurar() {
        given().contentType(ContentType.JSON).post("/v1/bundle/restaurar");
    }

    private static String arquivo(String caminho) {
        return given().get("/v1/bundle").jsonPath().getString("dados.arquivos.find { it.caminho == '" + caminho + "' }.conteudo");
    }

    private static void salvar(String caminho, String conteudo) {
        given().contentType(ContentType.JSON).body(Map.of("caminho", caminho, "conteudo", conteudo))
                .put("/v1/bundle/arquivos").then().statusCode(200);
    }

    @Test
    void suiteOriginalPassaComCobertura() {
        given().contentType(ContentType.JSON).when().post("/v1/testes/executar").then()
                .statusCode(200)
                .body("dados.passou", equalTo(true))
                .body("dados.total", greaterThan(8))
                .body("dados.testes.ok", everyItem(equalTo(true)))
                .body("dados.cobertura.percentual", greaterThan(50f))
                .body("dados.cobertura.arquivos.find { it.arquivo == 'lab/bundle/loja.rego' }.naoCobertas.size()", greaterThan(0))
                .body("chamadas[0].alvo", equalTo("PROCESSO"))
                .body("chamadas[0].cli", containsString("openpolicyagent/opa:1.23.2 test --format json bundle"));

        given().contentType(ContentType.JSON).post("/v1/testes/check").then().statusCode(200).body("dados.ok", equalTo(true));
        given().contentType(ContentType.JSON).post("/v1/testes/fmt").then().statusCode(200).body("dados.ok", equalTo(true));
    }

    @Test
    void testeQuebradoAparecePeloNome() {
        salvar("lab/bundle/loja_test.rego", arquivo("lab/bundle/loja_test.rego").replace("desconto == 10", "desconto == 99"));
        given().contentType(ContentType.JSON).when().post("/v1/testes/executar").then()
                .statusCode(200)
                .body("dados.passou", equalTo(false))
                .body("dados.falhas", equalTo(1))
                .body("dados.testes.find { !it.ok }.nome", equalTo("test_desconto_vip"))
                .body("dados.testes.find { !it.ok }.falha", not(nullValue()));
    }

    @Test
    void formatadorMostraODiffDeLinhas() {
        salvar("lab/bundle/loja.rego", arquivo("lab/bundle/loja.rego").replace("frete_gratis if input.cliente.vip", "frete_gratis   if    input.cliente.vip"));
        given().contentType(ContentType.JSON).when().post("/v1/testes/fmt").then()
                .statusCode(200)
                .body("dados.ok", equalTo(false))
                .body("dados.arquivos[0].arquivo", equalTo("lab/bundle/loja.rego"))
                .body("dados.arquivos[0].diff.find { it.tipo == '-' }.texto", equalTo("frete_gratis   if    input.cliente.vip"))
                .body("dados.arquivos[0].diff.find { it.tipo == '+' }.texto", equalTo("frete_gratis if input.cliente.vip"));
    }

    @Test
    void checkEstritoApontaVariavelNaoUsada() {
        salvar("lab/bundle/loja.rego", arquivo("lab/bundle/loja.rego") + "\nsobra if {\n\tx := 1\n\ttrue\n}\n");
        given().contentType(ContentType.JSON).when().post("/v1/testes/check").then()
                .statusCode(200)
                .body("dados.ok", equalTo(false))
                .body("dados.saida", containsString("x"));
        given().contentType(ContentType.JSON).post("/v1/testes/executar").then().statusCode(200)
                .body("dados.testes.ok", hasItem(true));
    }
}
