package br.gov.mt.pjc.opalab.features.jwt.services;

import br.gov.mt.pjc.opalab.features.emissor.services.EmissorService;
import br.gov.mt.pjc.opalab.features.jwt.dtos.AvaliarJwtDto;
import br.gov.mt.pjc.opalab.features.jwt.dtos.DecisaoJwtDto;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import br.gov.mt.pjc.opalab.shared.opa.OpaException;
import br.gov.mt.pjc.opalab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/** Módulo 4: o input traz só o cabeçalho Authorization; o OPA valida o JWT e extrai os papéis. */
@ApplicationScoped
public class JwtService {

    @Inject
    OpaClient opa;

    @Inject
    EmissorService emissor;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<DecisaoJwtDto> avaliar(AvaliarJwtDto pedido) {
        ObjectNode input = json.createObjectNode();
        input.put("authorization", "Bearer " + pedido.getToken());
        input.put("metodo", pedido.getMetodo() == null ? "GET" : pedido.getMetodo());
        ArrayNode caminho = input.putArray("caminho");
        for (String parte : (pedido.getCaminho() == null ? "/pedidos/101" : pedido.getCaminho()).substring(1).split("/")) {
            caminho.add(parte);
        }
        ObjectNode corpo = json.createObjectNode();
        corpo.set("input", input);
        JsonNode resultado = opa.avaliar("lab/jwt/decisao", "metrics=true", corpo).path("result");
        if (resultado.isMissingNode()) {
            throw new OpaException(404, "data.lab.jwt.decisao ficou indefinido: a política lab-jwt e data.lab.config estão carregadas?",
                    "/v1/data/lab/jwt/decisao", null);
        }
        return registro.resultado(new DecisaoJwtDto(
                resultado.path("allow").asBoolean(),
                JsonUtils.textos(resultado, "motivos"),
                resultado.path("valido").asBoolean(),
                JsonUtils.texto(resultado, "usuario"),
                JsonUtils.textos(resultado, "papeis"),
                JsonUtils.texto(resultado, "kid"),
                emissor.jwksUrlInterna()));
    }
}
