package br.gov.mt.pjc.opalab.features.filtros.services;

import br.gov.mt.pjc.opalab.features.api.services.ApiService;
import br.gov.mt.pjc.opalab.features.filtros.dtos.CompilarFiltroDto;
import br.gov.mt.pjc.opalab.features.filtros.dtos.FiltroDto;
import br.gov.mt.pjc.opalab.features.filtros.dtos.PedidoFiltradoDto;
import br.gov.mt.pjc.opalab.features.filtros.dtos.PoliticaFiltrosDto;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.PedidoDto;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import br.gov.mt.pjc.opalab.shared.opa.OpaException;
import br.gov.mt.pjc.opalab.shared.util.RecursosUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Módulo 9: partial evaluation. A Compile API avalia lab.filtros com input.pedido desconhecido e
 * devolve as condições que sobram; elas viram WHERE. A conferência pergunta pedido a pedido.
 */
@ApplicationScoped
public class FiltrosService {

    private static final Pattern PACOTE = Pattern.compile("(?m)^\\s*package\\s+lab\\.filtros\\s*$");
    private static final String TABELA = "pedidos";
    private static final String ACEITAR_SQL = "application/vnd.opa.sql.postgresql+json";

    @Inject
    OpaClient opa;

    @Inject
    ApiService api;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<PoliticaFiltrosDto> politica() {
        JsonNode resposta = opa.exigir(Requisicao.get("/v1/policies/" + Lab.POLITICA_FILTROS).aceitar(404)
                .cli("curl -s " + Lab.OPA_HOST + "/v1/policies/" + Lab.POLITICA_FILTROS + " | jq -r .result.raw")).getJson();
        String original = RecursosUtils.texto("politicas/" + Lab.POLITICA_FILTROS + ".rego");
        return registro.resultado(new PoliticaFiltrosDto(resposta.path("result").path("raw").asString(original), original));
    }

    public ResultadoDto<FiltroDto> compilar(CompilarFiltroDto pedido) {
        if (pedido.getPolitica() != null && !pedido.getPolitica().isBlank()) {
            if (!PACOTE.matcher(pedido.getPolitica()).find()) {
                throw new BadRequestException("A política precisa declarar \"package lab.filtros\".");
            }
            opa.exigir(Requisicao.putTexto("/v1/policies/" + Lab.POLITICA_FILTROS, pedido.getPolitica()));
        }
        Lab.Persona persona = Lab.persona(pedido.getUsuario());
        ObjectNode usuario = json.createObjectNode();
        usuario.put("nome", persona.usuario());
        usuario.set("papeis", json.valueToTree(persona.papeis()));

        // 1. Compile API clássica: consultas residuais em AST
        ObjectNode corpo = json.createObjectNode();
        corpo.put("query", "data.lab.filtros.allow == true");
        corpo.putArray("unknowns").add("input.pedido");
        corpo.putObject("input").set("usuario", usuario);
        JsonNode residual = opa.exigir(Requisicao.post("/v1/compile", corpo)).getJson().path("result");
        JsonNode consultas = residual.path("queries");
        List<List<String>> legiveis = new ArrayList<>();
        for (JsonNode consulta : consultas.values()) {
            List<String> expressoes = new ArrayList<>();
            consulta.values().forEach(expressao -> expressoes.add(TradutorConsultas.legivel(expressao)));
            legiveis.add(expressoes);
        }
        List<List<TradutorConsultas.Condicao>> condicoes = null;
        String where = null;
        String aviso = null;
        try {
            condicoes = TradutorConsultas.traduzir(consultas);
            where = TradutorConsultas.where(condicoes, TABELA);
        } catch (TradutorConsultas.NaoSuportadoException e) {
            aviso = e.getMessage();
        }

        // 2. O mesmo pelo tradutor nativo do OPA (endpoint da Compile API por caminho, Accept SQL)
        String sqlNativo = sqlNativo(usuario);

        // 3. Conferência: decisão individual para cada pedido
        List<PedidoDto> pedidos = api.lerCenario().pedidos();
        JsonNode dadosPedidos = opa.exigir(Requisicao.get("/v1/data/" + Lab.DADOS + "/pedidos").silenciosa()).getJson().path("result");
        List<PedidoFiltradoDto> resultado = new ArrayList<>();
        boolean confere = true;
        for (PedidoDto p : pedidos) {
            ObjectNode pedidoJson = ((ObjectNode) dadosPedidos.path(p.id()).deepCopy()).put("id", p.id());
            ObjectNode entrada = json.createObjectNode();
            ObjectNode input = entrada.putObject("input");
            input.set("usuario", usuario);
            input.set("pedido", pedidoJson);
            boolean individual = opa.avaliar("lab/filtros/allow", null, entrada).path("result").asBoolean(false);
            Boolean peloFiltro = condicoes == null ? null : TradutorConsultas.aceita(condicoes, pedidoJson);
            if (peloFiltro != null && peloFiltro != individual) {
                confere = false;
            }
            resultado.add(new PedidoFiltradoDto(p.id(), p.dono(), p.departamento(), p.valor(), p.status(), peloFiltro, individual));
        }
        return registro.resultado(new FiltroDto(persona.usuario(), legiveis, where, sqlNativo, aviso, residual, resultado,
                condicoes == null ? null : confere));
    }

    /** POST /v1/compile/lab/filtros/allow com Accept SQL: "WHERE pedidos.departamento = E'vendas'", "" = tudo. */
    private String sqlNativo(JsonNode usuario) {
        ObjectNode corpo = json.createObjectNode();
        corpo.putObject("input").set("usuario", usuario);
        corpo.putArray("unknowns").add("input.pedido");
        corpo.putObject("options").putObject("targetSQLTableMappings").putObject("postgresql")
                .putObject("pedido").put("$self", TABELA);
        try {
            JsonNode resposta = opa.exigir(Requisicao.post("/v1/compile/lab/filtros/allow", corpo).cabecalho("Accept", ACEITAR_SQL)).getJson();
            JsonNode consulta = resposta.path("result").path("query");
            if (consulta.isMissingNode()) {
                return "WHERE FALSE  -- nenhuma condição: o usuário não vê nada";
            }
            String texto = consulta.asString();
            return texto.isEmpty() ? "-- sem WHERE: o usuário vê tudo" : texto;
        } catch (OpaException e) {
            return "-- o OPA não conseguiu traduzir: " + e.getMessage();
        }
    }
}
