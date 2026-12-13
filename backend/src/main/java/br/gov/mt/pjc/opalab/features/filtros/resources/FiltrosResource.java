package br.gov.mt.pjc.opalab.features.filtros.resources;

import br.gov.mt.pjc.opalab.features.filtros.dtos.CompilarFiltroDto;
import br.gov.mt.pjc.opalab.features.filtros.dtos.FiltroDto;
import br.gov.mt.pjc.opalab.features.filtros.dtos.PoliticaFiltrosDto;
import br.gov.mt.pjc.opalab.features.filtros.services.FiltrosService;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/filtros")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Filtros de dados", description = "Compile API (partial evaluation): da política a um WHERE")
public class FiltrosResource {

    @Inject
    FiltrosService service;

    @GET
    @Path("/politica")
    @Operation(summary = "Texto atual de lab-filtros")
    public ResultadoDto<PoliticaFiltrosDto> politica() {
        return service.politica();
    }

    @POST
    @Path("/compilar")
    @Operation(summary = "POST /v1/compile com unknowns [input.pedido]: consultas residuais, WHERE e conferência")
    public ResultadoDto<FiltroDto> compilar(@Valid @NotNull CompilarFiltroDto pedido) {
        return service.compilar(pedido);
    }
}
