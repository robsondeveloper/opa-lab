package br.gov.mt.pjc.opalab.shared.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TarGzUtilsTest {

    @Test
    void deveEmpacotarEDesempacotarMantendoConteudo() {
        Map<String, byte[]> arquivos = new LinkedHashMap<>();
        arquivos.put("/.manifest", "{\"revision\":\"r1\",\"roots\":[\"lab/bundle\"]}".getBytes(StandardCharsets.UTF_8));
        arquivos.put("/lab/bundle/loja.rego", "package lab.bundle.loja\n\nx := \"ação\"\n".getBytes(StandardCharsets.UTF_8));
        Map<String, byte[]> lidos = TarGzUtils.desempacotar(TarGzUtils.empacotar(arquivos));
        // a leitura normaliza os nomes sem a barra inicial (o opa build grava assim; o opa sign, com barra)
        assertEquals(java.util.Set.of(".manifest", "lab/bundle/loja.rego"), lidos.keySet());
        arquivos.forEach((nome, bytes) -> assertEquals(new String(bytes, StandardCharsets.UTF_8),
                new String(lidos.get(nome.substring(1)), StandardCharsets.UTF_8)));
    }

    @Test
    void deveRecusarNomesQueNaoCabemNoCabecalhoUstar() {
        Map<String, byte[]> arquivos = Map.of("/lab/bundle/" + "x".repeat(100) + ".rego", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> TarGzUtils.empacotar(arquivos));
    }
}
