package br.gov.mt.pjc.opalab.features.console.resources;

import br.gov.mt.pjc.opalab.features.console.dtos.ConsoleDto;
import br.gov.mt.pjc.opalab.features.console.dtos.ConsoleRequestDto;
import br.gov.mt.pjc.opalab.features.console.services.ConsoleService;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/console")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Console", description = "Chamada livre à API REST do OPA ou à API HTTP do OpenFGA")
public class ConsoleResource {

    @Inject
    ConsoleService service;

    @POST
    @Operation(summary = "Chamar o OPA ou o OpenFGA ({store} no caminho vira o id do store lab)")
    public ResultadoDto<ConsoleDto> executar(@Valid @NotNull ConsoleRequestDto pedido) {
        return service.executar(pedido);
    }
}
