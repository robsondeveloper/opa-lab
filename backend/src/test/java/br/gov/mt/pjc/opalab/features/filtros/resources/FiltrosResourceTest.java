package br.gov.mt.pjc.opalab.features.filtros.resources;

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
import static org.hamcrest.Matchers.nullValue;

@QuarkusTest
class FiltrosResourceTest {

    private String original;

    @BeforeEach
    void preparar() {
        LabTeste.aguardarLabPronto();
        LabTeste.restaurarDepartamentos();
        original = given().get("/v1/filtros/politica").then().statusCode(200).extract().path("dados.original");
    }

    @AfterEach
    void restaurar() {
        given().contentType(ContentType.JSON).body(Map.of("usuario", "ana", "politica", original)).post("/v1/filtros/compilar");
    }

    private static io.restassured.response.ValidatableResponse compilar(Map<String, Object> pedido) {
        return given().contentType(ContentType.JSON).body(pedido).when().post("/v1/filtros/compilar").then().statusCode(200);
    }

    @Test
    void vendedorClienteEGerenteViramWhereQueConfereComAsDecisoesIndividuais() {
        compilar(Map.of("usuario", "bruno"))
                .body("dados.consultas", equalTo(List.of(List.of("input.pedido.departamento = \"vendas\""))))
                .body("dados.where", equalTo("WHERE (pedidos.departamento = 'vendas')"))
                .body("dados.sqlNativo", equalTo("WHERE pedidos.departamento = E'vendas'"))
                .body("dados.confere", equalTo(true))
                .body("dados.pedidos.findAll { it.individual }.id", equalTo(List.of("101", "103", "107", "108")))
                .body("chamadas[0].caminho", equalTo("/v1/compile"));

        compilar(Map.of("usuario", "carla"))
                .body("dados.where", equalTo("WHERE (pedidos.dono = 'carla')"))
                .body("dados.confere", equalTo(true));

        compilar(Map.of("usuario", "ana"))
                .body("dados.consultas", equalTo(List.of(List.of())))
                .body("dados.where", equalTo("WHERE TRUE"))
                .body("dados.pedidos.findAll { it.individual }.size()", equalTo(8));
    }

    @Test
    void operadorQueOTradutorNaoCobreFicaComOSqlNativo() {
        String politica = original + "\nallow if {\n\t\"cliente\" in input.usuario.papeis\n\tstartswith(input.pedido.status, \"pa\")\n}\n";
        compilar(Map.of("usuario", "carla", "politica", politica))
                .body("dados.where", nullValue())
                .body("dados.aviso", containsString("startswith"))
                .body("dados.sqlNativo", containsString("LIKE E'pa%'"))
                .body("dados.confere", nullValue());
    }
}
