package br.gov.mt.pjc.opalab.features.bundles.services;

import br.gov.mt.pjc.opalab.features.bundles.dtos.ArquivoBundleDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.AvaliacaoBundleDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.AvaliarBundleDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.EstadoBundleDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.PublicacaoDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.PublicarDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.SalvarArquivoDto;
import br.gov.mt.pjc.opalab.features.opa.dtos.StatusBundleDto;
import br.gov.mt.pjc.opalab.features.opa.services.ReceptorOpa;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Telas de bundle (módulo 7): espaço de trabalho, publicação e o que o OPA diz sobre a revisão ativa. */
@ApplicationScoped
public class BundleApiService {

    @Inject
    BundleService bundles;

    @Inject
    ReceptorOpa receptor;

    @Inject
    OpaClient opa;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<EstadoBundleDto> estado() {
        return registro.resultado(montarEstado(statusOpa()));
    }

    public ResultadoDto<ArquivoBundleDto> salvar(SalvarArquivoDto pedido) {
        return registro.resultado(bundles.salvar(pedido.getCaminho(), pedido.getConteudo()));
    }

    public ResultadoDto<EstadoBundleDto> restaurar() {
        bundles.restaurar();
        return registro.resultado(montarEstado(receptor.ultimoStatus()));
    }

    public ResultadoDto<PublicacaoDto> publicar(PublicarDto pedido) {
        return registro.resultado(bundles.publicar(pedido.getModo()));
    }

    public ResultadoDto<StatusBundleDto> status() {
        return registro.resultado(statusOpa());
    }

    /** POST /v1/data/lab/bundle/loja/resumo?provenance=true: o resultado e a revisão que decidiu. */
    public ResultadoDto<AvaliacaoBundleDto> avaliar(AvaliarBundleDto pedido) {
        ObjectNode corpo = json.createObjectNode();
        corpo.set("input", pedido.getInput());
        JsonNode resposta = opa.avaliar("lab/bundle/loja/resumo", "provenance=true", corpo);
        String revisao = resposta.path("provenance").path("bundles").path(Lab.BUNDLE).path("revision").asString(null);
        return registro.resultado(new AvaliacaoBundleDto(resposta.get("result"), revisao));
    }

    public byte[] espacoTarGz() {
        return bundles.espacoTarGz();
    }

    /** GET /v1/status do OPA (o mesmo conteúdo que o plugin de status envia ao backend). */
    private StatusBundleDto statusOpa() {
        JsonNode resposta = opa.exigir(Requisicao.get("/v1/status").aceitar(404, 500)).getJson();
        if (!resposta.has("result")) {
            return receptor.ultimoStatus();
        }
        return receptor.converterStatus(resposta.path("result"));
    }

    private EstadoBundleDto montarEstado(StatusBundleDto status) {
        PublicacaoDto publicada = bundles.publicada();
        return new EstadoBundleDto(bundles.arquivos(), bundles.manifestoPublicado(),
                publicada == null ? null : publicada.revisao(),
                status == null ? null : status.revisaoAtiva(),
                bundles.historico(), status, receptor.consultasBundle());
    }
}
