package br.gov.mt.pjc.opalab.shared.opa;

import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.opalab.shared.http.DependenciaIndisponivelException;
import br.gov.mt.pjc.opalab.shared.http.HttpInstrumentado;
import br.gov.mt.pjc.opalab.shared.http.PedidoHttp;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.http.RespostaHttp;
import br.gov.mt.pjc.opalab.shared.util.CliUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cliente da API REST do OPA ({@code /v1/data}, {@code /v1/policies}, {@code /v1/query}, {@code /v1/compile},
 * {@code /v1/status}, {@code /v1/config}, {@code /health}). HTTP puro: cada chamada passa por
 * {@link HttpInstrumentado} e aparece no terminal com o {@code curl} equivalente em localhost:28181.
 */
@ApplicationScoped
public class OpaClient {

    public static final String IDENTIDADE = "anônimo (--authentication=off)";

    @ConfigProperty(name = "opa.url")
    String url;

    @ConfigProperty(name = "opa.timeout", defaultValue = "15s")
    Duration timeout;

    @Inject
    HttpInstrumentado http;

    public String url() {
        return url;
    }

    /** Executa e devolve a resposta qualquer que seja o status (o service decide o que fazer). */
    public RespostaHttp executar(Requisicao requisicao) {
        PedidoHttp.PedidoHttpBuilder pedido = PedidoHttp.builder()
                .alvo(ChamadaDto.ALVO_OPA)
                .metodo(requisicao.getMetodo())
                .url(url + requisicao.getCaminho())
                .caminho(requisicao.getCaminho())
                .corpo(requisicao.corpoComoTexto())
                .identidade(IDENTIDADE)
                .cli(requisicao.getCli() != null ? requisicao.getCli() : cli(requisicao))
                .statusAceitos(requisicao.getAceitos())
                .registrada(!requisicao.isSilenciosa())
                .timeout(requisicao.getTimeout() != null ? requisicao.getTimeout() : timeout)
                .servico("OPA")
                .cabecalhosResposta(requisicao.getCabecalhosResposta().keySet());
        requisicao.getCabecalhos().forEach(pedido::cabecalho);
        if (requisicao.getTexto() != null) {
            pedido.cabecalho("Content-Type", requisicao.getTipoTexto());
        }
        return http.executar(pedido.build());
    }

    /** Executa e exige sucesso (2xx ou um status aceito); senão lança {@link OpaException}. */
    public RespostaHttp exigir(Requisicao requisicao) {
        RespostaHttp resposta = executar(requisicao);
        if (!resposta.sucesso() && !requisicao.getAceitos().contains(resposta.getStatus())) {
            throw new OpaException(resposta.getStatus(), HttpInstrumentado.mensagemErro(resposta),
                    requisicao.getCaminho(), codigo(resposta.getJson()));
        }
        return resposta;
    }

    /** GET /health em silêncio (health check do backend, espera da subida). */
    public boolean responde() {
        try {
            return executar(Requisicao.get("/health").silenciosa().timeout(Duration.ofSeconds(2))).sucesso();
        } catch (DependenciaIndisponivelException e) {
            return false;
        }
    }

    /** {@code POST /v1/data/<caminho>} com {"input": ...}; devolve a resposta inteira (result pode faltar). */
    public JsonNode avaliar(String caminho, String consulta, JsonNode corpo) {
        String alvo = "/v1/data/" + caminho + (consulta == null || consulta.isBlank() ? "" : "?" + consulta);
        return exigir(Requisicao.post(alvo, corpo)).getJson();
    }

    /** "curl -s -X POST http://localhost:28181/v1/data/... -d '{...}'", ou --data-binary para texto. */
    private static String cli(Requisicao requisicao) {
        String urlHost = Lab.OPA_HOST + requisicao.getCaminho();
        if (requisicao.getTexto() != null) {
            return CliUtils.curlTexto(requisicao.getMetodo(), urlHost, requisicao.getTipoTexto(), requisicao.getTexto());
        }
        List<String> cabecalhos = new ArrayList<>();
        for (Map.Entry<String, String> cabecalho : requisicao.getCabecalhos().entrySet()) {
            cabecalhos.add(cabecalho.getKey() + ": " + cabecalho.getValue());
        }
        return CliUtils.curl(requisicao.getMetodo(), urlHost, cabecalhos, requisicao.getCorpo());
    }

    private static String codigo(JsonNode corpo) {
        JsonNode erros = corpo.path("errors");
        if (erros.isArray() && !erros.isEmpty() && erros.get(0).path("code").isString()) {
            return erros.get(0).path("code").asString();
        }
        return corpo.path("code").asString(null);
    }
}
