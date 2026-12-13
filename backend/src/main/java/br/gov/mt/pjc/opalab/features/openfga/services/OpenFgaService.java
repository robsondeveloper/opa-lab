package br.gov.mt.pjc.opalab.features.openfga.services;

import br.gov.mt.pjc.opalab.features.openfga.dtos.CheckFgaDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.EstadoOpenFgaDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ExpandirDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ExpansaoFgaDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ListaFgaDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ListarObjetosDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ListarUsuariosDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.TuplaDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.TuplaFgaDto;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.openfga.OpenFgaClient;
import br.gov.mt.pjc.opalab.shared.util.CliUtils;
import br.gov.mt.pjc.opalab.shared.util.RecursosUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Módulo 10: ReBAC. O OpenFGA guarda relações (tuplas) e responde check, list-objects, list-users e expand. */
@ApplicationScoped
public class OpenFgaService {

    /** Quantos usersets o expand segue a partir da raiz (cada nível é uma chamada ao OpenFGA). */
    private static final int PROFUNDIDADE_EXPAND = 6;

    @Inject
    OpenFgaClient openfga;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<EstadoOpenFgaDto> estado() {
        return registro.resultado(montarEstado());
    }

    public ResultadoDto<EstadoOpenFgaDto> escrever(TuplaFgaDto tupla) {
        validarUsuario(tupla.getUser());
        String store = openfga.exigirStore();
        ObjectNode corpo = json.createObjectNode();
        corpo.putObject("writes").putArray("tuple_keys").add(chave(tupla.getUser(), tupla.getRelation(), tupla.getObject()));
        corpo.put("authorization_model_id", openfga.exigirModelo());
        openfga.exigir(Requisicao.post("/stores/" + store + "/write", corpo)
                .cli(CliUtils.fga("tuple", "write", "--store-id", store, tupla.getUser(), tupla.getRelation(), tupla.getObject())));
        return registro.resultado(montarEstado());
    }

    public ResultadoDto<EstadoOpenFgaDto> remover(TuplaFgaDto tupla) {
        String store = openfga.exigirStore();
        ObjectNode corpo = json.createObjectNode();
        corpo.putObject("deletes").putArray("tuple_keys").add(chave(tupla.getUser(), tupla.getRelation(), tupla.getObject()));
        corpo.put("authorization_model_id", openfga.exigirModelo());
        openfga.exigir(Requisicao.post("/stores/" + store + "/write", corpo)
                .cli(CliUtils.fga("tuple", "delete", "--store-id", store, tupla.getUser(), tupla.getRelation(), tupla.getObject())));
        return registro.resultado(montarEstado());
    }

    public ResultadoDto<CheckFgaDto> check(TuplaFgaDto tupla) {
        String store = openfga.exigirStore();
        ObjectNode corpo = json.createObjectNode();
        corpo.set("tuple_key", chave(tupla.getUser(), tupla.getRelation(), tupla.getObject()));
        corpo.put("authorization_model_id", openfga.exigirModelo());
        JsonNode resposta = openfga.exigir(Requisicao.post("/stores/" + store + "/check", corpo)
                .cli(CliUtils.fga("query", "check", "--store-id", store, tupla.getUser(), tupla.getRelation(), tupla.getObject()))).getJson();
        return registro.resultado(new CheckFgaDto(resposta.path("allowed").asBoolean(false)));
    }

    public ResultadoDto<ListaFgaDto> listarObjetos(ListarObjetosDto pedido) {
        if (pedido.getUser().contains("#")) {
            throw new BadRequestException("Em list-objects o usuário é tipo:id, sem #relação (ex.: user:carla)");
        }
        String store = openfga.exigirStore();
        ObjectNode corpo = json.createObjectNode();
        corpo.put("authorization_model_id", openfga.exigirModelo());
        corpo.put("type", pedido.getType());
        corpo.put("relation", pedido.getRelation());
        corpo.put("user", pedido.getUser());
        JsonNode resposta = openfga.exigir(Requisicao.post("/stores/" + store + "/list-objects", corpo)
                .cli(CliUtils.fga("query", "list-objects", "--store-id", store, pedido.getUser(), pedido.getRelation(), pedido.getType()))).getJson();
        List<String> itens = new ArrayList<>();
        resposta.path("objects").values().forEach(objeto -> itens.add(objeto.asString()));
        itens.sort(null);
        return registro.resultado(new ListaFgaDto(itens));
    }

    public ResultadoDto<ListaFgaDto> listarUsuarios(ListarUsuariosDto pedido) {
        String[] objeto = separar(pedido.getObject());
        String store = openfga.exigirStore();
        ObjectNode corpo = json.createObjectNode();
        corpo.put("authorization_model_id", openfga.exigirModelo());
        corpo.putObject("object").put("type", objeto[0]).put("id", objeto[1]);
        corpo.put("relation", pedido.getRelation());
        corpo.putArray("user_filters").addObject().put("type", pedido.getUserType());
        JsonNode resposta = openfga.exigir(Requisicao.post("/stores/" + store + "/list-users", corpo)
                .cli(CliUtils.fga("query", "list-users", "--store-id", store, "--object", pedido.getObject(),
                        "--relation", pedido.getRelation(), "--user-filter", pedido.getUserType()))).getJson();
        List<String> itens = new ArrayList<>();
        for (JsonNode usuario : resposta.path("users").values()) {
            if (usuario.has("object")) {
                itens.add(usuario.path("object").path("type").asString() + ":" + usuario.path("object").path("id").asString());
            } else if (usuario.has("userset")) {
                JsonNode us = usuario.path("userset");
                itens.add(us.path("type").asString() + ":" + us.path("id").asString() + "#" + us.path("relation").asString());
            } else if (usuario.has("wildcard")) {
                itens.add(usuario.path("wildcard").path("type").asString() + ":*");
            }
        }
        itens.sort(null);
        return registro.resultado(new ListaFgaDto(itens));
    }

    /** POST /expand na raiz e, recursivamente, nos usersets que aparecem (até PROFUNDIDADE_EXPAND níveis). */
    public ResultadoDto<ExpansaoFgaDto> expandir(ExpandirDto pedido) {
        String store = openfga.exigirStore();
        String modelo = openfga.exigirModelo();
        List<String> linhas = new ArrayList<>();
        JsonNode raiz = expandir(store, modelo, pedido.getObject(), pedido.getRelation(), 0, linhas, new HashSet<>());
        return registro.resultado(new ExpansaoFgaDto(raiz, linhas));
    }

    private JsonNode expandir(String store, String modelo, String objeto, String relacao, int nivel, List<String> linhas, Set<String> visitados) {
        String recuo = "  ".repeat(nivel * 2);
        String nome = objeto + "#" + relacao;
        if (!visitados.add(nome)) {
            linhas.add(recuo + nome + "  (já expandido acima)");
            return null;
        }
        ObjectNode corpo = json.createObjectNode();
        corpo.putObject("tuple_key").put("relation", relacao).put("object", objeto);
        corpo.put("authorization_model_id", modelo);
        JsonNode arvore = openfga.exigir(Requisicao.post("/stores/" + store + "/expand", corpo)
                .cli(CliUtils.fga("query", "expand", "--store-id", store, relacao, objeto))).getJson().path("tree");
        linhas.add(recuo + nome);
        no(store, modelo, arvore.path("root"), nivel, linhas, visitados);
        return arvore;
    }

    private void no(String store, String modelo, JsonNode no, int nivel, List<String> linhas, Set<String> visitados) {
        String recuo = "  ".repeat(nivel * 2 + 1);
        for (String operacao : List.of("union", "intersection")) {
            if (no.has(operacao)) {
                for (JsonNode filho : no.path(operacao).path("nodes").values()) {
                    no(store, modelo, filho, nivel, linhas, visitados);
                }
                return;
            }
        }
        if (no.has("difference")) {
            no(store, modelo, no.path("difference").path("base"), nivel, linhas, visitados);
            linhas.add(recuo + "∖ menos:");
            no(store, modelo, no.path("difference").path("subtract"), nivel, linhas, visitados);
            return;
        }
        JsonNode folha = no.path("leaf");
        if (folha.has("users")) {
            List<String> usuarios = new ArrayList<>();
            folha.path("users").path("users").values().forEach(u -> usuarios.add(u.asString()));
            linhas.add(recuo + "∪ diretos: " + (usuarios.isEmpty() ? "—" : String.join(", ", usuarios)));
            for (String usuario : usuarios) {
                if (usuario.contains("#")) {
                    seguir(store, modelo, usuario, nivel, linhas, visitados);
                }
            }
        } else if (folha.has("computed")) {
            String userset = folha.path("computed").path("userset").asString();
            linhas.add(recuo + "∪ quem tem " + userset);
            seguir(store, modelo, userset, nivel, linhas, visitados);
        } else if (folha.has("tupleToUserset")) {
            JsonNode ttu = folha.path("tupleToUserset");
            List<String> computados = new ArrayList<>();
            ttu.path("computed").values().forEach(c -> computados.add(c.path("userset").asString()));
            linhas.add(recuo + "∪ via " + ttu.path("tupleset").asString() + ": "
                    + (computados.isEmpty() ? "— (sem pai)" : String.join(", ", computados)));
            for (String userset : computados) {
                seguir(store, modelo, userset, nivel, linhas, visitados);
            }
        }
    }

    private void seguir(String store, String modelo, String userset, int nivel, List<String> linhas, Set<String> visitados) {
        if (nivel + 1 >= PROFUNDIDADE_EXPAND) {
            return;
        }
        int corte = userset.lastIndexOf('#');
        expandir(store, modelo, userset.substring(0, corte), userset.substring(corte + 1), nivel + 1, linhas, visitados);
    }

    private EstadoOpenFgaDto montarEstado() {
        String store = openfga.exigirStore();
        String modelo = openfga.exigirModelo();
        ObjectNode corpo = json.createObjectNode().put("page_size", 100);
        JsonNode tuplas = openfga.exigir(Requisicao.post("/stores/" + store + "/read", corpo)
                .cli(CliUtils.fga("tuple", "read", "--store-id", store))).getJson().path("tuples");
        List<TuplaDto> lista = new ArrayList<>();
        for (JsonNode tupla : tuplas.values()) {
            JsonNode chave = tupla.path("key");
            lista.add(new TuplaDto(chave.path("user").asString(), chave.path("relation").asString(), chave.path("object").asString()));
        }
        return new EstadoOpenFgaDto(store, modelo, RecursosUtils.texto("openfga/model.fga"), lista);
    }

    private ObjectNode chave(String usuario, String relacao, String objeto) {
        return json.createObjectNode().put("user", usuario).put("relation", relacao).put("object", objeto);
    }

    private static String[] separar(String objeto) {
        if (objeto.contains("#")) {
            throw new BadRequestException("Informe o objeto como tipo:id, sem #relação (ex.: document:balanco)");
        }
        return objeto.split(":", 2);
    }

    private static void validarUsuario(String usuario) {
        if (usuario.startsWith("document:")) {
            throw new BadRequestException("No modelo do lab, documento não é usuário de ninguém: use user:<nome> ou folder:<nome>");
        }
    }
}
