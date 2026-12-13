package br.gov.mt.pjc.opalab.features.sistema.resources;

import br.gov.mt.pjc.opalab.features.sistema.dtos.CredenciaisDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.SaudeDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.StatusDto;
import br.gov.mt.pjc.opalab.features.sistema.services.SistemaService;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/sistema")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Sistema", description = "Estado do OPA e do OpenFGA, preparação do lab e credenciais de estudo")
public class SistemaResource {

    @Inject
    SistemaService service;

    @GET
    @Path("/saude")
    @Operation(summary = "Estado resumido (curl -s 'http://localhost:28181/health?bundles'); nunca falha")
    public ResultadoDto<SaudeDto> saude() {
        return service.saude();
    }

    @GET
    @Path("/status")
    @Operation(summary = "Versão, bundle ativo, políticas carregadas, config do OPA e store do OpenFGA")
    public ResultadoDto<StatusDto> status() {
        return service.status();
    }

    @POST
    @Path("/preparar")
    @Operation(summary = "Criar (de forma idempotente) políticas, dados, bundle e store do OpenFGA")
    public ResultadoDto<PreparacaoDto> preparar() {
        return service.preparar();
    }

    @POST
    @Path("/recriar")
    @Operation(summary = "Apagar só o que é do lab (prefixos lab- e teste-, store lab) e preparar de novo")
    public ResultadoDto<PreparacaoDto> recriar() {
        return service.recriar();
    }

    @GET
    @Path("/credenciais")
    @Operation(summary = "Endereços, personas e comandos de CLI prontos para copiar")
    public ResultadoDto<CredenciaisDto> credenciais() {
        return service.credenciais();
    }
}
