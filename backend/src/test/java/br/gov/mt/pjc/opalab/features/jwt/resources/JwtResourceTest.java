package br.gov.mt.pjc.opalab.features.jwt.resources;

import br.gov.mt.pjc.opalab.apoio.LabTeste;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.jose4j.jwk.RsaJsonWebKey;
import org.jose4j.jwk.RsaJwkGenerator;
import org.jose4j.jws.AlgorithmIdentifiers;
import org.jose4j.jws.JsonWebSignature;
import org.jose4j.jwt.JwtClaims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

@QuarkusTest
class JwtResourceTest {

    @BeforeEach
    void aguardar() {
        LabTeste.aguardarLabPronto();
    }

    private static String emitir(Map<String, Object> pedido) {
        return given().contentType(ContentType.JSON).body(pedido).post("/v1/emissor/tokens")
                .then().statusCode(200).extract().path("dados.token");
    }

    private static io.restassured.response.ValidatableResponse avaliar(String token) {
        return given().contentType(ContentType.JSON).body(Map.of("token", token, "metodo", "GET", "caminho", "/pedidos/101"))
                .when().post("/v1/jwt/avaliar").then().statusCode(200);
    }

    @Test
    void deveAceitarTokenValidoDoEmissor() {
        avaliar(emitir(Map.of("usuario", "carla", "papeis", List.of("cliente"))))
                .body("dados.allow", equalTo(true))
                .body("dados.valido", equalTo(true))
                .body("dados.motivos", empty())
                .body("dados.usuario", equalTo("carla"))
                .body("dados.papeis", equalTo(List.of("cliente")));
    }

    @Test
    void deveRecusarTokenExpirado() throws InterruptedException {
        String token = emitir(Map.of("usuario", "carla", "papeis", List.of("cliente"), "ttlSegundos", 1));
        Thread.sleep(2100);
        avaliar(token).body("dados.allow", equalTo(false)).body("dados.valido", equalTo(false))
                .body("dados.motivos", hasItem(containsString("expirado")));
    }

    @Test
    void deveRecusarAudienciaErrada() {
        avaliar(emitir(Map.of("usuario", "carla", "papeis", List.of("cliente"), "aud", "outra-api")))
                .body("dados.allow", equalTo(false))
                .body("dados.motivos", hasItem(containsString("aud: outra-api não contém lab-api")));
    }

    @Test
    void deveRecusarChaveDesconhecida() throws Exception {
        String issuer = given().get("/v1/emissor/chaves").then().statusCode(200).extract().path("dados.issuer");
        RsaJsonWebKey estranha = RsaJwkGenerator.generateJwk(2048);
        estranha.setKeyId("chave-estranha");
        JwtClaims claims = new JwtClaims();
        claims.setIssuer(issuer);
        claims.setAudience("lab-api");
        claims.setExpirationTimeMinutesInTheFuture(5);
        claims.setIssuedAtToNow();
        claims.setClaim("preferred_username", "carla");
        claims.setClaim("realm_access", Map.of("roles", List.of("cliente")));
        JsonWebSignature jws = new JsonWebSignature();
        jws.setPayload(claims.toJson());
        jws.setKey(estranha.getPrivateKey());
        jws.setKeyIdHeaderValue(estranha.getKeyId());
        jws.setAlgorithmHeaderValue(AlgorithmIdentifiers.RSA_USING_SHA256);
        avaliar(jws.getCompactSerialization())
                .body("dados.allow", equalTo(false))
                .body("dados.motivos", hasItem(containsString("a chave chave-estranha não está na JWKS")));
    }

    @Test
    void deveRecusarAssinaturaAdulterada() {
        String[] partes = emitir(Map.of("usuario", "carla", "papeis", List.of("cliente"))).split("\\.");
        avaliar(partes[0] + "." + partes[1] + ".AAAA" + partes[2])
                .body("dados.allow", equalTo(false))
                .body("dados.motivos", hasItem(containsString("assinatura: inválida")));
    }

    @Test
    void deveRecusarTokenMalformadoNaValidacao() {
        given().contentType(ContentType.JSON).body(Map.of("token", "nao-e-jwt")).when().post("/v1/jwt/avaliar").then()
                .statusCode(400);
    }
}
