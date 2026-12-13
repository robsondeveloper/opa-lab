package br.gov.mt.pjc.opalab.features.sistema.resources;

import br.gov.mt.pjc.opalab.apoio.LabTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.in;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class SistemaResourceTest {

    @BeforeEach
    void aguardar() {
        LabTeste.aguardarLabPronto();
    }

    @Test
    void deveMostrarOLabPreparadoEAPreparacaoIdempotente() {
        given().when().get("/v1/sistema/saude").then()
                .statusCode(200)
                .body("dados.estado", equalTo("ATIVO"))
                .body("dados.versao", equalTo("1.23.2"))
                .body("chamadas[0].caminho", equalTo("/health?bundles"))
                .body("chamadas[0].alvo", equalTo("OPA"));

        given().when().get("/v1/sistema/status").then()
                .statusCode(200)
                .body("dados.opa.saudavel", equalTo(true))
                .body("dados.opa.politicas.id", hasItems("lab-rego", "lab-api", "lab-jwt", "lab-filtros"))
                .body("dados.opa.bundle.revisaoAtiva", notNullValue())
                .body("dados.opa.config.bundles.lab.signing.keyid", equalTo("lab-bundle"))
                .body("dados.openfga.disponivel", equalTo(true))
                .body("dados.openfga.tuplas", equalTo(7))
                .body("dados.emissor.kidAtual", notNullValue());

        // O preparar já rodou na subida: rodar de novo não cria nada
        given().contentType(ContentType.JSON).when().post("/v1/sistema/preparar").then()
                .statusCode(200)
                .body("dados.passos.situacao", everyItem(in(new String[]{"JA_EXISTIA", "ATUALIZADO"})))
                .body("dados.passos.situacao", not(hasItem("CRIADO")))
                .body("chamadas.alvo", hasItems("OPA", "OPENFGA"));

        given().when().get("/v1/sistema/credenciais").then()
                .statusCode(200)
                .body("dados.personas.usuario", hasItems("ana", "bruno", "carla"))
                .body("dados.enderecos.url", hasItem("http://localhost:28181/health?bundles"))
                .body("dados.comandos", hasItem(containsString("openfga/cli:v0.9.0 query check")));
    }

    @Test
    void deveResponderEmPortuguesQuandoOMetodoNaoExiste() {
        given().when().get("/v1/sistema/preparar").then()
                .statusCode(405)
                .body("mensagem", containsString("Método HTTP não permitido"));
    }
}
