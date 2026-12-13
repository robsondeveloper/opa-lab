package br.gov.mt.pjc.opalab.features.rego.services;

import br.gov.mt.pjc.opalab.features.rego.dtos.AvaliacaoRegoDto;
import br.gov.mt.pjc.opalab.features.rego.dtos.AvaliarRegoDto;
import br.gov.mt.pjc.opalab.features.rego.dtos.PoliticaRegoDto;
import br.gov.mt.pjc.opalab.features.rego.dtos.ResultadoCliDto;
import br.gov.mt.pjc.opalab.features.rego.enums.EstadoAvaliacaoEnum;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import br.gov.mt.pjc.opalab.shared.processo.ExecutorProcessos;
import br.gov.mt.pjc.opalab.shared.processo.ResultadoProcesso;
import br.gov.mt.pjc.opalab.shared.util.CliUtils;
import br.gov.mt.pjc.opalab.shared.util.MascaraUtils;
import br.gov.mt.pjc.opalab.shared.util.RecursosUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.MissingNode;
import tools.jackson.databind.node.ObjectNode;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Módulo 2: grava a política lab-rego pela API REST e avalia de dois jeitos (API e opa eval), para
 * mostrar que dão o mesmo resultado e que existem três estados: permitido, negado e indefinido.
 */
@ApplicationScoped
public class RegoService {

    private static final Pattern PACOTE = Pattern.compile("(?m)^\\s*package\\s+lab\\.rego\\s*$");
    private static final String INPUT_EXEMPLO = """
            {"usuario": {"nome": "bruno", "papel": "vendedor"}, "acao": "ler",
             "pedido": {"itens": [{"sku": "camiseta", "quantidade": 2, "disponivel": 10},
                                  {"sku": "caneca", "quantidade": 1, "disponivel": 0}]}}""";

    @Inject
    OpaClient opa;

    @Inject
    ExecutorProcessos executor;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<PoliticaRegoDto> politica() {
        JsonNode resposta = opa.exigir(Requisicao.get("/v1/policies/" + Lab.POLITICA_REGO).aceitar(404)
                .cli("curl -s " + Lab.OPA_HOST + "/v1/policies/" + Lab.POLITICA_REGO + " | jq -r .result.raw")).getJson();
        String original = RecursosUtils.texto("politicas/" + Lab.POLITICA_REGO + ".rego");
        String texto = resposta.path("result").path("raw").asString(original);
        return registro.resultado(new PoliticaRegoDto(texto, original, json.readTree(INPUT_EXEMPLO), "allow"));
    }

    public ResultadoDto<AvaliacaoRegoDto> avaliar(AvaliarRegoDto pedido) {
        String politica = pedido.getPolitica();
        String regra = pedido.getRegra() == null ? "allow" : pedido.getRegra();
        if (!PACOTE.matcher(politica).find()) {
            throw new BadRequestException("A política precisa declarar \"package lab.rego\": é o caminho data.lab.rego que esta tela avalia.");
        }
        if (!pedido.getInput().isObject()) {
            throw new BadRequestException("O input precisa ser um objeto JSON, ex.: {\"usuario\": {\"papel\": \"gerente\"}}");
        }
        // 1. Grava (o OPA compila na hora: erro de sintaxe volta 400 com linha e coluna)
        opa.exigir(Requisicao.putTexto("/v1/policies/" + Lab.POLITICA_REGO, politica));

        // 2. Avalia pela API REST, com o trace completo e as métricas
        ObjectNode corpo = json.createObjectNode();
        corpo.set("input", pedido.getInput());
        JsonNode resposta = opa.avaliar("lab/rego/" + regra, "explain=full&metrics=true&pretty=true", corpo);
        JsonNode resultado = resposta.has("result") ? resposta.get("result") : MissingNode.getInstance();
        EstadoAvaliacaoEnum estado = EstadoAvaliacaoEnum.de(resultado);
        List<String> explicacao = new ArrayList<>();
        resposta.path("explanation").values().forEach(linha -> explicacao.add(linha.isString() ? linha.asString() : linha.toString()));

        // 3. Avalia com o binário: opa eval -d politica.rego -i input.json 'data.lab.rego.<regra>'
        ResultadoCliDto cli = avaliarComCli(politica, pedido.getInput(), regra);
        boolean iguais = !cli.disponivel() || (cli.estado().equals(estado.name())
                && Objects.equals(resultado.isMissingNode() ? null : resultado, cli.resultado()));
        return registro.resultado(new AvaliacaoRegoDto(estado.name(), resultado.isMissingNode() ? null : resultado,
                explicacao, resposta.get("metrics"), cli, iguais));
    }

    private ResultadoCliDto avaliarComCli(String politica, JsonNode input, String regra) {
        if (!executor.disponivel()) {
            return new ResultadoCliDto(null, null, false);
        }
        String consulta = "data.lab.rego." + regra;
        Path dir = executor.novoDiretorio();
        try {
            executor.gravar(dir, Map.of("politica.rego", politica, "input.json", input.toString()));
            String cli = "curl -s " + Lab.OPA_HOST + "/v1/policies/" + Lab.POLITICA_REGO + " | jq -r .result.raw > politica.rego"
                    + " && echo " + CliUtils.delimitar(MascaraUtils.mascarar(input).toString()) + " > input.json && "
                    + CliUtils.opaDocker("-v \"$PWD:/w\" -w /w", "eval -d politica.rego -i input.json " + CliUtils.delimitar(consulta) + " --format json");
            ResultadoProcesso saida = executor.executar(dir, List.of("eval", "-d", "politica.rego", "-i", "input.json", consulta, "--format", "json"),
                    cli, "# politica.rego (" + politica.lines().count() + " linhas) e input.json", Set.of());
            JsonNode valor = MissingNode.getInstance();
            try {
                JsonNode documento = json.readTree(saida.saida());
                JsonNode expressoes = documento.path("result").path(0).path("expressions");
                if (!expressoes.isMissingNode()) {
                    valor = expressoes.path(0).path("value");
                }
            } catch (JacksonException e) {
                // saída não-JSON (erro): fica indefinido e o terminal mostra a mensagem
            }
            EstadoAvaliacaoEnum estado = EstadoAvaliacaoEnum.de(valor);
            return new ResultadoCliDto(estado.name(), valor.isMissingNode() ? null : valor, true);
        } finally {
            executor.apagar(dir);
        }
    }
}
