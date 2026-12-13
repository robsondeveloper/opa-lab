package br.gov.mt.pjc.opalab.apoio;

import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Apoio dos testes de integração. Eles falam com o OPA e o OpenFGA de verdade e o OPA busca bundles,
 * JWKS e envia decision logs ao endereço backend:28380: rode-os na rede do compose com o alias
 * "backend" (o comando está no README), com o backend do compose parado.
 */
public final class LabTeste {

    private LabTeste() {
    }

    /** O preparar roda em segundo plano na subida: espera o lab ficar ATIVO (OPA com o bundle desta instância). */
    public static void aguardarLabPronto() {
        aguardar("o lab ficar ATIVO", Duration.ofSeconds(90), () -> {
            JsonPath saude = given().get("/v1/sistema/saude").jsonPath();
            if ("DEGRADADO".equals(saude.getString("dados.estado"))) {
                given().contentType(ContentType.JSON).post("/v1/sistema/preparar");
            }
            return saude.getString("dados.estado");
        }, "ATIVO"::equals);
        String publicada = given().get("/v1/bundle").jsonPath().getString("dados.revisaoPublicada");
        aguardarRevisaoAtiva(publicada, Duration.ofSeconds(30));
    }

    /** Os departamentos mudam no módulo 5 (e o preparar não os sobrescreve): fixa os originais. */
    public static void restaurarDepartamentos() {
        given().contentType(ContentType.JSON).body(java.util.Map.of("departamento", "gerencia")).put("/v1/dados/departamentos/ana");
        given().contentType(ContentType.JSON).body(java.util.Map.of("departamento", "vendas")).put("/v1/dados/departamentos/bruno");
    }

    public static void aguardarRevisaoAtiva(String revisao, Duration limite) {
        aguardar("o OPA ativar a revisão " + revisao, limite,
                () -> given().get("/v1/bundle/status").jsonPath().getString("dados.revisaoAtiva"), revisao::equals);
    }

    public static <T> T aguardar(String oQue, Duration limite, Supplier<T> leitura, Predicate<T> pronto) {
        long fim = System.nanoTime() + limite.toNanos();
        T valor = leitura.get();
        while (!pronto.test(valor)) {
            if (System.nanoTime() > fim) {
                throw new AssertionError("Tempo esgotado esperando " + oQue + " (último valor: " + valor + ")");
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
            valor = leitura.get();
        }
        return valor;
    }

    /** Testes que usam opa eval/test/build precisam do binário (vem na imagem do backend). */
    public static void exigirBinarioOpa() {
        String binario = System.getProperty("lab.opa.binario", System.getenv().getOrDefault("LAB_OPA_BINARIO", "/usr/local/bin/opa"));
        assumeTrue(Files.isExecutable(Path.of(binario)), "binário opa ausente em " + binario);
    }
}
