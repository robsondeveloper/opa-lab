package br.gov.mt.pjc.opalab.features.api.services;

import br.gov.mt.pjc.opalab.features.api.dtos.CenarioApiDto;
import br.gov.mt.pjc.opalab.features.api.dtos.DecidirApiDto;
import br.gov.mt.pjc.opalab.features.api.dtos.DecisaoApiDto;
import br.gov.mt.pjc.opalab.features.api.dtos.PersonaApiDto;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.PedidoDto;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import br.gov.mt.pjc.opalab.shared.opa.OpaException;
import br.gov.mt.pjc.opalab.shared.util.JsonUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Módulos 3 e 8: a loja pergunta ao OPA se uma operação é permitida (RBAC + ABAC). */
@ApplicationScoped
public class ApiService {

    @Inject
    OpaClient opa;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<CenarioApiDto> cenario() {
        return registro.resultado(lerCenario());
    }

    /** GET /v1/data/lab/dados: o que a política lab.api consulta além do input. */
    public CenarioApiDto lerCenario() {
        JsonNode dados = opa.exigir(Requisicao.get("/v1/data/" + Lab.DADOS)).getJson().path("result");
        if (dados.isMissingNode()) {
            throw new OpaException(404, "data.lab.dados não existe", "/v1/data/" + Lab.DADOS, null);
        }
        Map<String, String> departamentos = new LinkedHashMap<>(JsonUtils.mapa(dados.path("departamentos")));
        List<PersonaApiDto> personas = Lab.PERSONAS.stream()
                .map(p -> new PersonaApiDto(p.usuario(), p.papeis(), departamentos.get(p.usuario()), p.descricao())).toList();
        return new CenarioApiDto(personas, pedidos(dados.path("pedidos")), departamentos, dados.path("horario"));
    }

    public static List<PedidoDto> pedidos(JsonNode pedidos) {
        List<PedidoDto> lista = new ArrayList<>();
        for (Map.Entry<String, JsonNode> pedido : pedidos.properties()) {
            JsonNode p = pedido.getValue();
            lista.add(new PedidoDto(pedido.getKey(), p.path("dono").asString(null), p.path("departamento").asString(null),
                    p.path("valor").asDouble(), p.path("status").asString(null)));
        }
        return lista;
    }

    public ResultadoDto<DecisaoApiDto> decidir(DecidirApiDto pedido) {
        Lab.Persona persona = Lab.persona(pedido.getUsuario());
        ObjectNode input = json.createObjectNode();
        input.put("metodo", pedido.getMetodo());
        ArrayNode caminho = input.putArray("caminho");
        for (String parte : pedido.getCaminho().substring(1).split("/")) {
            caminho.add(parte);
        }
        ObjectNode usuario = input.putObject("usuario");
        usuario.put("nome", persona.usuario());
        usuario.set("papeis", json.valueToTree(persona.papeis()));
        input.put("hora", pedido.getHora());
        if (pedido.getSenha() != null && !pedido.getSenha().isBlank()) {
            input.put("senha", pedido.getSenha());
        }
        if (pedido.getCartao() != null && !pedido.getCartao().isBlank()) {
            input.put("cartao", pedido.getCartao());
        }
        StringBuilder consulta = new StringBuilder("metrics=true");
        if (pedido.isExplicar()) {
            consulta.append("&explain=full&pretty=true");
        }
        if (pedido.isProveniencia()) {
            consulta.append("&provenance=true");
        }
        ObjectNode corpo = json.createObjectNode();
        corpo.set("input", input);
        JsonNode resposta = opa.avaliar("lab/api/decisao", consulta.toString(), corpo);
        JsonNode resultado = resposta.path("result");
        if (resultado.isMissingNode()) {
            throw new OpaException(404, "data.lab.api.decisao ficou indefinido: a política lab-api está carregada?",
                    "/v1/data/lab/api/decisao", null);
        }
        List<String> explicacao = null;
        if (resposta.has("explanation")) {
            explicacao = new ArrayList<>();
            for (JsonNode linha : resposta.path("explanation").values()) {
                explicacao.add(linha.isString() ? linha.asString() : linha.toString());
            }
        }
        return registro.resultado(new DecisaoApiDto(resultado.path("allow").asBoolean(),
                JsonUtils.textos(resultado, "motivos"), input, resposta.path("decision_id").asString(null),
                explicacao, resposta.get("provenance"), resposta.get("metrics")));
    }
}
