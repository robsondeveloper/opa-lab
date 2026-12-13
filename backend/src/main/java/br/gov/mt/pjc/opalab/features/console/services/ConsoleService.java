package br.gov.mt.pjc.opalab.features.console.services;

import br.gov.mt.pjc.opalab.features.console.dtos.ConsoleDto;
import br.gov.mt.pjc.opalab.features.console.dtos.ConsoleRequestDto;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.HttpInstrumentado;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.http.RespostaHttp;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import br.gov.mt.pjc.opalab.shared.openfga.OpenFgaClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.regex.Pattern;

/**
 * Chamada livre à API REST do OPA ou à API HTTP do OpenFGA: o mesmo que um curl. Algumas operações que
 * destruiriam o laboratório ficam bloqueadas (com a alternativa).
 */
@ApplicationScoped
public class ConsoleService {

    private static final Pattern DATA_RAIZ = Pattern.compile("^/v1/data/?(\\?.*)?$");
    private static final Pattern POLITICA = Pattern.compile("^/v1/policies/([^/?]+)(\\?.*)?$");
    private static final Pattern STORE = Pattern.compile("^/stores/([^/?]+)/?(\\?.*)?$");
    private static final int[] ACEITOS = {400, 401, 403, 404, 405, 409, 415, 422, 500, 501};

    @Inject
    OpaClient opa;

    @Inject
    OpenFgaClient openfga;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<ConsoleDto> executar(ConsoleRequestDto pedido) {
        String alvo = pedido.getAlvo() == null ? "OPA" : pedido.getAlvo();
        String metodo = pedido.getMetodo();
        String caminho = pedido.getCaminho().trim();
        boolean ehOpa = "OPA".equals(alvo);
        if (!ehOpa && caminho.contains("{store}")) {
            caminho = caminho.replace("{store}", openfga.exigirStore());
        }
        bloquear(alvo, metodo, caminho, ehOpa ? null : openfga.storeIdConhecido());
        Requisicao requisicao = Requisicao.de(metodo, caminho).aceitar(ACEITOS);
        String corpo = pedido.getCorpo();
        if (corpo != null && !corpo.isBlank()) {
            if (ehOpa && POLITICA.matcher(caminho).matches() && "PUT".equals(metodo)) {
                requisicao.texto(corpo, "text/plain");
            } else {
                requisicao.corpo(corpoJson(corpo));
            }
        }
        RespostaHttp resposta = ehOpa ? opa.executar(requisicao) : openfga.executar(requisicao);
        JsonNode conteudo = resposta.getJson();
        if (conteudo == null || conteudo.isMissingNode()) {
            String texto = resposta.getTexto();
            conteudo = texto == null || texto.isBlank() ? null : json.getNodeFactory().stringNode(texto);
        }
        return registro.resultado(new ConsoleDto(resposta.getStatus(), conteudo,
                resposta.sucesso() ? null : HttpInstrumentado.mensagemErro(resposta)));
    }

    static void bloquear(String alvo, String metodo, String caminho, String storeLab) {
        if (caminho.contains("..") || caminho.contains("//")) {
            throw new BadRequestException("Caminho inválido: sem .. nem //.");
        }
        if ("OPA".equals(alvo)) {
            if (!caminho.startsWith("/v1/") && !caminho.startsWith("/health")) {
                throw new BadRequestException("No OPA, o console chama /v1/... (API REST) e /health.");
            }
            if (!"GET".equals(metodo) && !"POST".equals(metodo) && DATA_RAIZ.matcher(caminho).matches()) {
                throw new BadRequestException("O console do lab não troca nem apaga o documento data inteiro: "
                        + "grave em um caminho, ex.: PUT /v1/data/lab/dados/horario. Para voltar ao início, use Recriar.");
            }
            var politica = POLITICA.matcher(caminho);
            if ("DELETE".equals(metodo) && politica.matches()) {
                String id = politica.group(1);
                if (!id.startsWith("lab-") && !id.startsWith(Lab.PREFIXO_TESTE)) {
                    throw new BadRequestException("O console só apaga políticas com prefixo lab- ou teste- "
                            + "(as do bundle se mudam publicando uma revisão).");
                }
            }
            return;
        }
        if (!caminho.startsWith("/stores") && !caminho.startsWith("/healthz")) {
            throw new BadRequestException("No OpenFGA, o console chama /stores... e /healthz. Use {store} no lugar do id do store lab.");
        }
        var store = STORE.matcher(caminho);
        if ("DELETE".equals(metodo) && store.matches() && store.group(1).equals(storeLab)) {
            throw new BadRequestException("O console do lab não apaga o store lab: use Recriar na tela Início (apaga e prepara de novo).");
        }
    }

    private JsonNode corpoJson(String corpo) {
        try {
            return json.readTree(corpo);
        } catch (JacksonException e) {
            throw new BadRequestException("O corpo não é um JSON válido: " + e.getOriginalMessage());
        }
    }
}
