package br.gov.mt.pjc.opalab.features.dados.services;

import br.gov.mt.pjc.opalab.features.bundles.services.BundleService;
import br.gov.mt.pjc.opalab.features.dados.dtos.ComparacaoFontesDto;
import br.gov.mt.pjc.opalab.features.dados.dtos.DadosLabDto;
import br.gov.mt.pjc.opalab.features.dados.dtos.DepartamentosDto;
import br.gov.mt.pjc.opalab.features.dados.dtos.FonteDto;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import br.gov.mt.pjc.opalab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Módulo 5: o mesmo dado por push, por bundle e por http.send (com e sem cache). */
@ApplicationScoped
public class DadosService {

    private static final List<String[]> FONTES = List.of(
            new String[]{"PUSH", "fonte_push", "data.lab.dados, gravado pela API REST: muda na hora"},
            new String[]{"BUNDLE", "fonte_bundle", "data.lab.bundle, dentro do bundle: muda só na próxima revisão ativada"},
            new String[]{"HTTP_SEND", "fonte_http", "http.send ao serviço de RH a cada decisão: sempre fresco, paga a latência"},
            new String[]{"HTTP_SEND_CACHE", "fonte_http_cache", "http.send com force_cache (30 s): rápido, pode ficar desatualizado"});

    @Inject
    OpaClient opa;

    @Inject
    ServicoRh rh;

    @Inject
    BundleService bundles;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<DadosLabDto> dados() {
        JsonNode base = opa.exigir(Requisicao.get("/v1/data/" + Lab.DADOS)).getJson().path("result");
        JsonNode bundle = opa.exigir(Requisicao.get("/v1/data/lab/bundle")).getJson().path("result");
        JsonNode virtual = opa.exigir(Requisicao.get("/v1/data/lab/api")).getJson().path("result");
        String revisao = bundles.publicada() == null ? null : bundles.publicada().revisao();
        return registro.resultado(new DadosLabDto(nulo(base), nulo(bundle), nulo(virtual), revisao));
    }

    /** Muda no "RH" (fonte da verdade) e replica para o OPA por push: PUT /v1/data/lab/dados/departamentos. */
    public ResultadoDto<DepartamentosDto> alterar(String usuario, String departamento) {
        rh.alterar(usuario, departamento);
        JsonNode atual = opa.exigir(Requisicao.get("/v1/data/" + Lab.DADOS + "/departamentos")).getJson().path("result");
        ObjectNode novo = atual.isObject() ? (ObjectNode) atual.deepCopy() : json.createObjectNode();
        novo.put(usuario, departamento);
        opa.exigir(Requisicao.put("/v1/data/" + Lab.DADOS + "/departamentos", novo));
        return registro.resultado(new DepartamentosDto(JsonUtils.mapa(novo)));
    }

    public ResultadoDto<ComparacaoFontesDto> comparar(String usuario) {
        List<FonteDto> fontes = new ArrayList<>();
        ObjectNode corpo = json.createObjectNode();
        corpo.putObject("input").put("usuario", usuario);
        for (String[] fonte : FONTES) {
            JsonNode resposta = opa.avaliar("lab/api/" + fonte[1], "metrics=true", corpo);
            JsonNode metricas = resposta.path("metrics");
            Double ms = metricas.has("timer_rego_query_eval_ns")
                    ? Math.round(metricas.path("timer_rego_query_eval_ns").asLong() / 10_000.0) / 100.0 : null;
            fontes.add(new FonteDto(fonte[0], fonte[1], resposta.path("result").asString(null), ms, fonte[2]));
        }
        return registro.resultado(new ComparacaoFontesDto(usuario, fontes));
    }

    /** O serviço de RH que o OPA consulta. Demora 80 ms de propósito (um serviço remoto de verdade). */
    public Map<String, String> externos() {
        try {
            Thread.sleep(80);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return rh.departamentos();
    }

    private static JsonNode nulo(JsonNode no) {
        return no.isMissingNode() ? null : no;
    }
}
