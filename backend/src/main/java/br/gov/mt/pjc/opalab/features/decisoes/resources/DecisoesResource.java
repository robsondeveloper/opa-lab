package br.gov.mt.pjc.opalab.features.decisoes.resources;

import br.gov.mt.pjc.opalab.features.decisoes.dtos.AlterarMascaramentoDto;
import br.gov.mt.pjc.opalab.features.decisoes.dtos.DecisoesDto;
import br.gov.mt.pjc.opalab.features.decisoes.dtos.MascaramentoDto;
import br.gov.mt.pjc.opalab.features.decisoes.services.DecisoesService;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/decisoes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Decision logs", description = "Auditoria de cada decisão e mascaramento com system.log.mask")
public class DecisoesResource {

    @Inject
    DecisoesService service;

    @GET
    @Operation(summary = "Decision logs recebidos do OPA (os 100 mais recentes) e o estado da máscara")
    public ResultadoDto<DecisoesDto> listar() {
        return service.listar();
    }

    @PUT
    @Path("/mascaramento")
    @Operation(summary = "Ligar ou desligar system.log.mask (PUT /v1/data/lab/dados/log)")
    public ResultadoDto<MascaramentoDto> alterar(@NotNull AlterarMascaramentoDto pedido) {
        return service.alterarMascaramento(pedido.isAtivo());
    }
}
