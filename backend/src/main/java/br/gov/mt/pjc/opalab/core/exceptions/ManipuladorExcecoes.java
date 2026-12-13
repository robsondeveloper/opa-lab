package br.gov.mt.pjc.opalab.core.exceptions;

import br.gov.mt.pjc.opalab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.opalab.shared.http.DependenciaIndisponivelException;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.opa.OpaException;
import br.gov.mt.pjc.opalab.shared.openfga.OpenFgaException;
import br.gov.mt.pjc.opalab.shared.processo.ProcessoException;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.List;

/**
 * Converte exceções num corpo JSON simples: {@code {"status", "mensagem", "chamadas"}}. As chamadas
 * feitas até o erro vão junto, para o terminal mostrar exatamente onde o OPA ou o OpenFGA recusou.
 *
 * <p>Erros de Bean Validation continuam com o formato padrão do Quarkus (status 400 + violations).
 */
public class ManipuladorExcecoes {

    private static final Logger LOG = Logger.getLogger(ManipuladorExcecoes.class);

    @Inject
    RegistroChamadas registro;

    @ServerExceptionMapper
    public Response mapear(WebApplicationException excecao) {
        int status = excecao.getResponse().getStatus();
        String mensagem = excecao.getMessage();
        // As mensagens padrão do JAX-RS ("HTTP 404 Not Found") vêm em inglês
        if (mensagem == null || mensagem.startsWith("HTTP " + status)) {
            mensagem = switch (status) {
                case 404 -> "Endpoint não encontrado: confira o caminho em docs/API.md ou no Swagger (/q/swagger-ui).";
                case 405 -> "Método HTTP não permitido neste endpoint: confira docs/API.md.";
                case 406 -> "Formato de resposta não suportado: este endpoint responde JSON.";
                case 415 -> "Envie o corpo como JSON (Content-Type: application/json).";
                default -> "Requisição inválida (HTTP " + status + ").";
            };
        }
        return responder(status, mensagem);
    }

    @ServerExceptionMapper
    public Response mapear(OpaException excecao) {
        String caminho = excecao.getCaminho() == null ? "" : excecao.getCaminho().replaceFirst("\\?.*", "");
        return switch (excecao.getStatus()) {
            case 400 -> responder(400, "O OPA recusou: " + excecao.getMessage());
            case 404 -> responder(404, "Não encontrado no OPA: " + caminho + " — " + excecao.getMessage()
                    + ". As políticas do lab existem? Use Preparar na tela Início.");
            // Erros de avaliação (conflito entre regras, http.send com erro...) chegam como 500 do OPA
            case 500 -> responder(400, "O OPA não conseguiu avaliar: " + excecao.getMessage());
            default -> {
                LOG.errorf("OPA respondeu %d em %s: %s", excecao.getStatus(), caminho, excecao.getMessage());
                yield responder(502, "O OPA respondeu com erro " + excecao.getStatus() + ": " + excecao.getMessage());
            }
        };
    }

    @ServerExceptionMapper
    public Response mapear(OpenFgaException excecao) {
        return switch (excecao.getStatus()) {
            case 400, 409, 422 -> responder(excecao.getStatus() == 422 ? 400 : excecao.getStatus(), "O OpenFGA recusou: " + excecao.getMessage());
            case 404 -> responder(404, "Não encontrado no OpenFGA: " + excecao.getMessage());
            case 503 -> responder(503, excecao.getMessage());
            default -> responder(502, "O OpenFGA respondeu com erro " + excecao.getStatus() + ": " + excecao.getMessage());
        };
    }

    @ServerExceptionMapper
    public Response mapear(ProcessoException excecao) {
        return responder(excecao.getStatus(), excecao.getMessage());
    }

    @ServerExceptionMapper
    public Response mapear(DependenciaIndisponivelException excecao) {
        LOG.warn(excecao.getMessage());
        return responder(excecao.isTimeout() ? 504 : 503, excecao.getMessage());
    }

    @ServerExceptionMapper
    public Response mapear(IllegalArgumentException excecao) {
        return responder(400, excecao.getMessage());
    }

    private Response responder(int status, String mensagem) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErroDto(status, mensagem, chamadas()))
                .build();
    }

    private List<ChamadaDto> chamadas() {
        return RegistroChamadas.ativo() ? registro.chamadas() : List.of();
    }
}
