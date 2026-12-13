package br.gov.mt.pjc.opalab.features.decisoes.services;

import br.gov.mt.pjc.opalab.features.decisoes.dtos.DecisoesDto;
import br.gov.mt.pjc.opalab.features.decisoes.dtos.MascaramentoDto;
import br.gov.mt.pjc.opalab.features.opa.services.ReceptorOpa;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Módulo 8: decision logs recebidos e a política system.log.mask (ligada por data.lab.dados.log). */
@ApplicationScoped
public class DecisoesService {

    @Inject
    ReceptorOpa receptor;

    @Inject
    OpaClient opa;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<DecisoesDto> listar() {
        boolean ativo = opa.exigir(Requisicao.get("/v1/data/" + Lab.DADOS + "/log/mascarar")).getJson()
                .path("result").asBoolean(false);
        return registro.resultado(new DecisoesDto(ativo, receptor.total(), receptor.decisoes().stream().limit(100).toList()));
    }

    public ResultadoDto<MascaramentoDto> alterarMascaramento(boolean ativo) {
        ObjectNode log = json.createObjectNode().put("mascarar", ativo);
        opa.exigir(Requisicao.put("/v1/data/" + Lab.DADOS + "/log", log));
        return registro.resultado(new MascaramentoDto(ativo));
    }
}
