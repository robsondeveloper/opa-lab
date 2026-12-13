package br.gov.mt.pjc.opalab.shared.http;

import lombok.Getter;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Uma requisição ao OPA ou ao OpenFGA, montada pelos services de forma fluente:
 * {@code Requisicao.post("/v1/data/lab/api/decisao", corpo).aceitar(404)}. O cliente de cada servidor
 * completa a URL, a identidade e a CLI equivalente padrão.
 */
@Getter
public class Requisicao {

    private final String metodo;
    private final String caminho;
    private JsonNode corpo;
    private String texto;
    private String tipoTexto = "text/plain";
    private final Set<Integer> aceitos = new LinkedHashSet<>();
    private final Map<String, String> cabecalhos = new LinkedHashMap<>();
    private final Map<String, String> cabecalhosResposta = new LinkedHashMap<>();
    private boolean silenciosa;
    private String cli;
    private Duration timeout;

    private Requisicao(String metodo, String caminho) {
        this.metodo = metodo;
        this.caminho = caminho;
    }

    public static Requisicao de(String metodo, String caminho) {
        return new Requisicao(metodo, caminho);
    }

    public static Requisicao get(String caminho) {
        return new Requisicao("GET", caminho);
    }

    public static Requisicao delete(String caminho) {
        return new Requisicao("DELETE", caminho);
    }

    public static Requisicao post(String caminho, JsonNode corpo) {
        return new Requisicao("POST", caminho).corpo(corpo);
    }

    public static Requisicao put(String caminho, JsonNode corpo) {
        return new Requisicao("PUT", caminho).corpo(corpo);
    }

    /** PUT com corpo de texto (uma política Rego em {@code PUT /v1/policies/<id>}). */
    public static Requisicao putTexto(String caminho, String texto) {
        Requisicao requisicao = new Requisicao("PUT", caminho);
        requisicao.texto = texto;
        return requisicao;
    }

    public Requisicao corpo(JsonNode corpo) {
        this.corpo = corpo;
        return this;
    }

    public Requisicao texto(String texto, String tipo) {
        this.texto = texto;
        this.tipoTexto = tipo;
        return this;
    }

    /** Status de erro esperados no fluxo normal: não viram exceção nem aparecem como erro no terminal. */
    public Requisicao aceitar(int... status) {
        for (int s : status) {
            aceitos.add(s);
        }
        return this;
    }

    public Requisicao cabecalho(String nome, String valor) {
        cabecalhos.put(nome, valor);
        return this;
    }

    /** Mostra este cabeçalho da resposta no terminal (ETag, Content-Type). */
    public Requisicao mostrarCabecalhoResposta(String nome) {
        cabecalhosResposta.put(nome.toLowerCase(), nome);
        return this;
    }

    /** Não registra no terminal (badge de saúde, espera em laço). */
    public Requisicao silenciosa() {
        this.silenciosa = true;
        return this;
    }

    public Requisicao cli(String cli) {
        this.cli = cli;
        return this;
    }

    public Requisicao timeout(Duration timeout) {
        this.timeout = timeout;
        return this;
    }

    /** Corpo como texto, para enviar: o JSON serializado ou o texto cru. */
    public String corpoComoTexto() {
        if (texto != null) {
            return texto;
        }
        return corpo == null ? null : corpo.toString();
    }
}
