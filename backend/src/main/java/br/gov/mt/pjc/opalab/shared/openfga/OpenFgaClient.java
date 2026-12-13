package br.gov.mt.pjc.opalab.shared.openfga;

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

/**
 * Cliente da API HTTP do OpenFGA ({@code /stores}, {@code /stores/{id}/authorization-models},
 * {@code /write}, {@code /read}, {@code /check}, {@code /list-objects}, {@code /list-users}, {@code /expand}).
 *
 * <p>Guarda o id do store {@code lab}: o OpenFGA roda em memória, então um restart apaga o store e o id
 * guardado deixa de valer. Quando isso acontece, o cache é limpo e o aluno usa Preparar.
 */
@ApplicationScoped
public class OpenFgaClient {

    public static final String IDENTIDADE = "anônimo (authn none)";

    @ConfigProperty(name = "openfga.url")
    String url;

    @ConfigProperty(name = "openfga.timeout", defaultValue = "15s")
    Duration timeout;

    @Inject
    HttpInstrumentado http;

    private volatile String storeId;
    private volatile String modeloId;

    public String url() {
        return url;
    }

    public RespostaHttp executar(Requisicao requisicao) {
        PedidoHttp.PedidoHttpBuilder pedido = PedidoHttp.builder()
                .alvo(ChamadaDto.ALVO_OPENFGA)
                .metodo(requisicao.getMetodo())
                .url(url + requisicao.getCaminho())
                .caminho(requisicao.getCaminho())
                .corpo(requisicao.corpoComoTexto())
                .identidade(IDENTIDADE)
                .cli(requisicao.getCli() != null ? requisicao.getCli()
                        : CliUtils.curl(requisicao.getMetodo(), Lab.OPENFGA_HOST + requisicao.getCaminho(), java.util.List.of(), requisicao.getCorpo()))
                .statusAceitos(requisicao.getAceitos())
                .registrada(!requisicao.isSilenciosa())
                .timeout(requisicao.getTimeout() != null ? requisicao.getTimeout() : timeout)
                .servico("OpenFGA");
        requisicao.getCabecalhos().forEach(pedido::cabecalho);
        RespostaHttp resposta = http.executar(pedido.build());
        if (storeId != null && requisicao.getCaminho().startsWith("/stores/" + storeId) && storeSumiu(resposta)) {
            esquecerStore();
        }
        return resposta;
    }

    public RespostaHttp exigir(Requisicao requisicao) {
        RespostaHttp resposta = executar(requisicao);
        if (!resposta.sucesso() && !requisicao.getAceitos().contains(resposta.getStatus())) {
            String codigo = resposta.getJson().path("code").asString(null);
            if (storeSumiu(resposta)) {
                throw new OpenFgaException(503, "O store lab não existe mais no OpenFGA (ele roda em memória e foi "
                        + "reiniciado?). Use Preparar na tela Início.", requisicao.getCaminho(), codigo);
            }
            throw new OpenFgaException(resposta.getStatus(), HttpInstrumentado.mensagemErro(resposta),
                    requisicao.getCaminho(), codigo);
        }
        return resposta;
    }

    public boolean responde() {
        try {
            return executar(Requisicao.get("/healthz").silenciosa().timeout(Duration.ofSeconds(2))).sucesso();
        } catch (DependenciaIndisponivelException e) {
            return false;
        }
    }

    /** Procura o store "lab" (GET /stores) e guarda o id. Devolve null se não existir. */
    public String localizarStore(boolean registrar) {
        Requisicao requisicao = Requisicao.get("/stores?page_size=100").cli(CliUtils.fga("store", "list"));
        if (!registrar) {
            requisicao.silenciosa();
        }
        JsonNode stores = exigir(requisicao).getJson().path("stores");
        for (JsonNode store : stores.values()) {
            boolean apagado = store.hasNonNull("deleted_at");
            if (Lab.STORE.equals(store.path("name").asString(null)) && !apagado) {
                String id = store.path("id").asString();
                if (!id.equals(storeId)) {
                    modeloId = null;
                }
                storeId = id;
                return storeId;
            }
        }
        esquecerStore();
        return null;
    }

    /** Id do store lab (procura se ainda não souber); 503 orientando o aluno se não existir. */
    public String exigirStore() {
        String id = storeId != null ? storeId : localizarStore(true);
        if (id == null) {
            throw new OpenFgaException(503, "O store lab não existe no OpenFGA (ele roda em memória). "
                    + "Use Preparar na tela Início.", "/stores", "store_id_not_found");
        }
        return id;
    }

    /** Id do modelo mais recente (modelos são imutáveis: cada gravação gera um id novo). */
    public String exigirModelo() {
        String store = exigirStore();
        if (modeloId == null) {
            JsonNode modelos = exigir(Requisicao.get("/stores/" + store + "/authorization-models?page_size=1")
                    .cli(CliUtils.fga("model", "list", "--store-id", store))).getJson().path("authorization_models");
            modeloId = modelos.isArray() && !modelos.isEmpty() ? modelos.get(0).path("id").asString() : null;
        }
        if (modeloId == null) {
            throw new OpenFgaException(503, "O store lab ainda não tem modelo de autorização. Use Preparar na tela Início.",
                    "/stores/" + store + "/authorization-models", null);
        }
        return modeloId;
    }

    public String storeIdConhecido() {
        return storeId;
    }

    public void definirModelo(String id) {
        this.modeloId = id;
    }

    public void esquecerStore() {
        storeId = null;
        modeloId = null;
    }

    private static boolean storeSumiu(RespostaHttp resposta) {
        String codigo = resposta.getJson().path("code").asString("");
        return (resposta.getStatus() == 404 || resposta.getStatus() == 400) && codigo.contains("store_id_not_found");
    }
}
