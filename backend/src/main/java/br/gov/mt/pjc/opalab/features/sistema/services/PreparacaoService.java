package br.gov.mt.pjc.opalab.features.sistema.services;

import br.gov.mt.pjc.opalab.features.bundles.enums.ModoPublicacaoEnum;
import br.gov.mt.pjc.opalab.features.bundles.services.BundleService;
import br.gov.mt.pjc.opalab.features.dados.services.ServicoRh;
import br.gov.mt.pjc.opalab.features.emissor.services.EmissorService;
import br.gov.mt.pjc.opalab.features.opa.services.ReceptorOpa;
import br.gov.mt.pjc.opalab.features.sistema.dtos.PassoPreparacaoDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.opalab.features.sistema.enums.SituacaoPassoEnum;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import br.gov.mt.pjc.opalab.shared.openfga.OpenFgaClient;
import br.gov.mt.pjc.opalab.shared.util.CliUtils;
import br.gov.mt.pjc.opalab.shared.util.RecursosUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cria, de forma idempotente, tudo o que o lab usa: as quatro políticas pela API REST do OPA, os
 * documentos {@code data.lab.dados} e {@code data.lab.config}, a primeira revisão do bundle e, no OpenFGA,
 * o store {@code lab}, o modelo e as tuplas de exemplo. Rodar duas vezes seguidas: tudo {@code JA_EXISTIA}.
 */
@ApplicationScoped
public class PreparacaoService {

    @Inject
    OpaClient opa;

    @Inject
    OpenFgaClient openfga;

    @Inject
    BundleService bundles;

    @Inject
    EmissorService emissor;

    @Inject
    ReceptorOpa receptor;

    @Inject
    ServicoRh rh;

    @Inject
    JsonMapper json;

    @ConfigProperty(name = "lab.backend.url-interna")
    String urlInterna;

    public synchronized PreparacaoDto preparar() {
        List<PassoPreparacaoDto> passos = new ArrayList<>();
        prepararPoliticas(passos);
        prepararDados(passos);
        prepararConfig(passos);
        prepararBundle(passos);
        prepararOpenFga(passos);
        return new PreparacaoDto(passos);
    }

    /** Apaga só o que é do lab (políticas lab- e teste-, data.lab.dados e data.lab.config, store lab) e prepara de novo. */
    public synchronized PreparacaoDto recriar() {
        for (String id : politicasCarregadas().keySet()) {
            if (id.startsWith("lab-") || id.startsWith(Lab.PREFIXO_TESTE)) {
                opa.exigir(Requisicao.delete("/v1/policies/" + id).aceitar(404));
            }
        }
        opa.exigir(Requisicao.delete("/v1/data/" + Lab.DADOS).aceitar(404));
        opa.exigir(Requisicao.delete("/v1/data/" + Lab.CONFIG).aceitar(404));
        rh.restaurar();
        bundles.restaurar();
        bundles.publicar(ModoPublicacaoEnum.NORMAL);
        receptor.limpar();
        String store = openfga.localizarStore(true);
        if (store != null) {
            openfga.exigir(Requisicao.delete("/stores/" + store).aceitar(404)
                    .cli(CliUtils.fga("store", "delete", "--store-id", store)));
            openfga.esquecerStore();
        }
        return preparar();
    }

    /** id → texto (raw) das políticas carregadas no OPA. */
    public Map<String, String> politicasCarregadas() {
        JsonNode lista = opa.exigir(Requisicao.get("/v1/policies")
                .cli("curl -s " + Lab.OPA_HOST + "/v1/policies | jq '.result[].id'")).getJson().path("result");
        Map<String, String> politicas = new HashMap<>();
        for (JsonNode politica : lista.values()) {
            politicas.put(politica.path("id").asString(), politica.path("raw").asString(""));
        }
        return politicas;
    }

    private void prepararPoliticas(List<PassoPreparacaoDto> passos) {
        Map<String, String> carregadas = politicasCarregadas();
        for (String id : Lab.POLITICAS) {
            String texto = RecursosUtils.texto("politicas/" + id + ".rego");
            String atual = carregadas.get(id);
            SituacaoPassoEnum situacao;
            if (atual == null) {
                situacao = SituacaoPassoEnum.CRIADO;
            } else if (Lab.POLITICAS_EDITAVEIS.contains(id) || atual.equals(texto)) {
                situacao = SituacaoPassoEnum.JA_EXISTIA;
            } else {
                situacao = SituacaoPassoEnum.ATUALIZADO;
            }
            if (situacao != SituacaoPassoEnum.JA_EXISTIA) {
                opa.exigir(Requisicao.putTexto("/v1/policies/" + id, texto));
            }
            passos.add(passo("Política " + id + " (PUT /v1/policies/" + id + ")", situacao));
        }
    }

    private void prepararDados(List<PassoPreparacaoDto> passos) {
        JsonNode atual = opa.exigir(Requisicao.get("/v1/data/" + Lab.DADOS)).getJson();
        SituacaoPassoEnum situacao = SituacaoPassoEnum.JA_EXISTIA;
        if (!atual.has("result")) {
            opa.exigir(Requisicao.put("/v1/data/" + Lab.DADOS, json.readTree(RecursosUtils.texto("dados/dados.json"))));
            situacao = SituacaoPassoEnum.CRIADO;
        }
        passos.add(passo("Documento data.lab.dados (departamentos, horário, pedidos, máscara dos logs)", situacao));
    }

    private void prepararConfig(List<PassoPreparacaoDto> passos) {
        JsonNode esperado = configEsperada();
        JsonNode atual = opa.exigir(Requisicao.get("/v1/data/" + Lab.CONFIG)).getJson();
        SituacaoPassoEnum situacao;
        if (!atual.has("result")) {
            situacao = SituacaoPassoEnum.CRIADO;
        } else if (atual.get("result").equals(esperado)) {
            situacao = SituacaoPassoEnum.JA_EXISTIA;
        } else {
            situacao = SituacaoPassoEnum.ATUALIZADO;
        }
        if (situacao != SituacaoPassoEnum.JA_EXISTIA) {
            opa.exigir(Requisicao.put("/v1/data/" + Lab.CONFIG, esperado));
        }
        passos.add(passo("Documento data.lab.config (JWKS do emissor e serviço de departamentos)", situacao));
    }

    /** O que as políticas lab.jwt e lab.api precisam saber sobre o backend (endereços internos). */
    public JsonNode configEsperada() {
        ObjectNode config = json.createObjectNode();
        ObjectNode jwt = config.putObject("jwt");
        jwt.put("jwks_url", emissor.jwksUrlInterna());
        jwt.put("issuer", emissor.issuer());
        jwt.put("audiencia", Lab.AUDIENCIA);
        config.put("departamentos_url", urlInterna + "/v1/dados/externos/departamentos");
        return config;
    }

    private void prepararBundle(List<PassoPreparacaoDto> passos) {
        SituacaoPassoEnum situacao = SituacaoPassoEnum.JA_EXISTIA;
        if (bundles.publicada() == null) {
            bundles.publicar(ModoPublicacaoEnum.NORMAL);
            situacao = SituacaoPassoEnum.CRIADO;
        }
        passos.add(passo("Bundle lab publicado (revisão " + bundles.publicada().revisao() + ", raízes "
                + String.join(" e ", Lab.RAIZES_BUNDLE) + ")", situacao));
    }

    private void prepararOpenFga(List<PassoPreparacaoDto> passos) {
        String store = openfga.localizarStore(true);
        SituacaoPassoEnum situacaoStore = SituacaoPassoEnum.JA_EXISTIA;
        if (store == null) {
            ObjectNode corpo = json.createObjectNode().put("name", Lab.STORE);
            store = openfga.exigir(Requisicao.post("/stores", corpo).cli(CliUtils.fga("store", "create", "--name", Lab.STORE)))
                    .getJson().path("id").asString();
            openfga.localizarStore(false);
            situacaoStore = SituacaoPassoEnum.CRIADO;
        }
        passos.add(passo("Store lab no OpenFGA (em memória)", situacaoStore));

        JsonNode modelos = openfga.exigir(Requisicao.get("/stores/" + store + "/authorization-models?page_size=1")
                .cli(CliUtils.fga("model", "list", "--store-id", store))).getJson().path("authorization_models");
        SituacaoPassoEnum situacaoModelo = SituacaoPassoEnum.JA_EXISTIA;
        String modelo;
        if (modelos.isArray() && !modelos.isEmpty()) {
            modelo = modelos.get(0).path("id").asString();
        } else {
            JsonNode corpo = json.readTree(RecursosUtils.texto("openfga/model.json"));
            modelo = openfga.exigir(Requisicao.post("/stores/" + store + "/authorization-models", corpo)
                            .cli(CliUtils.fga("model", "write", "--store-id", store, "--file", "backend/src/main/resources/openfga/model.fga")))
                    .getJson().path("authorization_model_id").asString();
            situacaoModelo = SituacaoPassoEnum.CRIADO;
        }
        openfga.definirModelo(modelo);
        passos.add(passo("Modelo de autorização (user, folder, document)", situacaoModelo));

        ArrayNode exemplo = (ArrayNode) json.readTree(RecursosUtils.texto("openfga/tuplas.json"));
        Set<String> existentes = new HashSet<>();
        for (JsonNode tupla : lerTuplas(store)) {
            existentes.add(chave(tupla.path("key")));
        }
        ArrayNode faltando = json.createArrayNode();
        for (JsonNode tupla : exemplo.values()) {
            if (!existentes.contains(chave(tupla))) {
                faltando.add(tupla);
            }
        }
        SituacaoPassoEnum situacaoTuplas = faltando.isEmpty() ? SituacaoPassoEnum.JA_EXISTIA
                : faltando.size() == exemplo.size() ? SituacaoPassoEnum.CRIADO : SituacaoPassoEnum.ATUALIZADO;
        if (!faltando.isEmpty()) {
            ObjectNode corpo = json.createObjectNode();
            corpo.putObject("writes").set("tuple_keys", faltando);
            corpo.put("authorization_model_id", modelo);
            openfga.exigir(Requisicao.post("/stores/" + store + "/write", corpo)
                    .cli(CliUtils.fga("tuple", "write", "--store-id", store, "--file", "backend/src/main/resources/openfga/tuplas.json")));
        }
        passos.add(passo(exemplo.size() + " tuplas de exemplo (pastas loja e financeiro, documentos balanco, relatorio e catalogo)", situacaoTuplas));
    }

    /** POST /stores/{id}/read sem filtro: todas as tuplas (o lab tem poucas). */
    public List<JsonNode> lerTuplas(String store) {
        ObjectNode corpo = json.createObjectNode().put("page_size", 100);
        JsonNode tuplas = openfga.exigir(Requisicao.post("/stores/" + store + "/read", corpo)
                .cli(CliUtils.fga("tuple", "read", "--store-id", store))).getJson().path("tuples");
        List<JsonNode> lista = new ArrayList<>();
        tuplas.values().forEach(lista::add);
        return lista;
    }

    private static String chave(JsonNode tupla) {
        return tupla.path("user").asString() + "|" + tupla.path("relation").asString() + "|" + tupla.path("object").asString();
    }

    private static PassoPreparacaoDto passo(String descricao, SituacaoPassoEnum situacao) {
        return new PassoPreparacaoDto(descricao, situacao.name());
    }
}
