package br.gov.mt.pjc.opalab.features.rego.resources;

import br.gov.mt.pjc.opalab.features.rego.dtos.AvaliacaoRegoDto;
import br.gov.mt.pjc.opalab.features.rego.dtos.AvaliarRegoDto;
import br.gov.mt.pjc.opalab.features.rego.dtos.PoliticaRegoDto;
import br.gov.mt.pjc.opalab.features.rego.services.RegoService;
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

@Path("/rego")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Rego", description = "Primeiros passos: editor de política + input, avaliados pela API e por opa eval")
public class RegoResource {

    @Inject
    RegoService service;

    @GET
    @Path("/politica")
    @Operation(summary = "Texto atual de lab-rego e um input de exemplo (curl -s http://localhost:28181/v1/policies/lab-rego)")
    public ResultadoDto<PoliticaRegoDto> politica() {
        return service.politica();
    }

    @POST
    @Path("/avaliar")
    @Operation(summary = "Gravar lab-rego e avaliar data.lab.rego.<regra> pela API (explain=full) e por opa eval")
    public ResultadoDto<AvaliacaoRegoDto> avaliar(@Valid @NotNull AvaliarRegoDto pedido) {
        return service.avaliar(pedido);
    }
}
