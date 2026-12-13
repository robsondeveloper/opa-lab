package br.gov.mt.pjc.opalab.features.bundles.resources;

import br.gov.mt.pjc.opalab.apoio.LabTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class BundleResourceTest {

    private static final String LOJA = "lab/bundle/loja.rego";

    @BeforeEach
    void preparar() {
        LabTeste.aguardarLabPronto();
        LabTeste.exigirBinarioOpa();
    }

    @AfterEach
    void restaurar() {
        given().contentType(ContentType.JSON).post("/v1/bundle/restaurar");
        String revisao = given().contentType(ContentType.JSON).body(Map.of()).post("/v1/bundle/publicar")
                .then().statusCode(200).extract().path("dados.revisao");
        LabTeste.aguardarRevisaoAtiva(revisao, Duration.ofSeconds(30));
    }

    private static String loja() {
        return given().get("/v1/bundle").jsonPath().getString("dados.arquivos.find { it.caminho == '" + LOJA + "' }.conteudo");
    }

    private static void salvar(String conteudo) {
        given().contentType(ContentType.JSON).body(Map.of("caminho", LOJA, "conteudo", conteudo))
                .when().put("/v1/bundle/arquivos").then().statusCode(200).body("dados.modificado", equalTo(true));
    }

    private static String publicar(String modo) {
        return given().contentType(ContentType.JSON).body(Map.of("modo", modo)).when().post("/v1/bundle/publicar").then()
                .statusCode(200).body("dados.assinado", equalTo(true)).extract().path("dados.revisao");
    }

    private static void aguardarErro(String trecho) {
        LabTeste.aguardar("o OPA recusar o bundle", Duration.ofSeconds(30),
                () -> given().get("/v1/bundle/status").jsonPath().getList("dados.erros.mensagem", String.class),
                erros -> erros.stream().anyMatch(e -> e.contains(trecho)));
    }

    @Test
    void novaRevisaoFicaAtivaEmAte30SegundosComManifestoEAssinatura() {
        salvar(loja() + "\nversao_teste := \"nova\"\n");
        String revisao = publicar("NORMAL");
        given().get("/v1/bundle").then()
                .body("dados.manifesto.revision", equalTo(revisao))
                .body("dados.manifesto.roots", equalTo(List.of("lab/bundle", "system/log")))
                .body("dados.publicacoes[0].arquivos", hasItems(".manifest", ".signatures.json"));
        LabTeste.aguardarRevisaoAtiva(revisao, Duration.ofSeconds(30));

        given().contentType(ContentType.JSON)
                .body(Map.of("input", Map.of("cliente", Map.of("vip", true), "pedido", Map.of("valor", 50, "itens", List.of()))))
                .when().post("/v1/bundle/avaliar").then()
                .statusCode(200)
                .body("dados.revisao", equalTo(revisao))
                .body("dados.resultado.frete_gratis", equalTo(true))
                .body("chamadas[0].caminho", containsString("provenance=true"));
    }

    @Test
    void bundleInvalidoOuAdulteradoNaoSubstituiARevisaoAtiva() {
        String ativa = given().get("/v1/bundle/status").jsonPath().getString("dados.revisaoAtiva");
        salvar(loja() + "\nquebrada if {\n");

        // O opa build compila antes de publicar: nada é publicado
        given().contentType(ContentType.JSON).body(Map.of("modo", "NORMAL")).when().post("/v1/bundle/publicar").then()
                .statusCode(400)
                .body("mensagem", containsString("rego_parse_error"))
                .body("chamadas[0].alvo", equalTo("PROCESSO"));

        // Publicado sem compilar: o OPA baixa, recusa e mantém a revisão anterior
        publicar("SEM_COMPILAR");
        aguardarErro("unexpected eof");
        given().get("/v1/bundle/status").then().body("dados.revisaoAtiva", equalTo(ativa));

        // Alterado depois da assinatura: o hash não bate
        given().contentType(ContentType.JSON).post("/v1/bundle/restaurar");
        publicar("ADULTERADO");
        aguardarErro("digest mismatch");
        given().get("/v1/bundle/status").then().body("dados.revisaoAtiva", equalTo(ativa));
    }

    @Test
    void espacoDeTrabalhoPodeSerBaixadoParaACli() {
        given().get("/v1/bundle/espaco.tar.gz").then()
                .statusCode(200)
                .contentType(startsWith("application/gzip"));
    }
}
