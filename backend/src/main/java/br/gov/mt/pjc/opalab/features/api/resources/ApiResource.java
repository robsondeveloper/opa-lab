package br.gov.mt.pjc.opalab.features.api.resources;

import br.gov.mt.pjc.opalab.features.api.dtos.CenarioApiDto;
import br.gov.mt.pjc.opalab.features.api.dtos.DecidirApiDto;
import br.gov.mt.pjc.opalab.features.api.dtos.DecisaoApiDto;
import br.gov.mt.pjc.opalab.features.api.services.ApiService;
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

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Políticas de API", description = "RBAC + ABAC: a loja pergunta se GET/POST/DELETE /pedidos/{id} é permitido")
public class ApiResource {

    @Inject
    ApiService service;

    @GET
    @Path("/cenario")
    @Operation(summary = "Personas, pedidos e horário comercial (curl -s http://localhost:28181/v1/data/lab/dados)")
    public ResultadoDto<CenarioApiDto> cenario() {
        return service.cenario();
    }

    @POST
    @Path("/decisao")
    @Operation(summary = "Avaliar data.lab.api.decisao (curl -s -X POST http://localhost:28181/v1/data/lab/api/decisao -d '{\"input\":{...}}')")
    public ResultadoDto<DecisaoApiDto> decidir(@Valid @NotNull DecidirApiDto pedido) {
        return service.decidir(pedido);
    }
}
