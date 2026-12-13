package br.gov.mt.pjc.opalab.features.jwt.resources;

import br.gov.mt.pjc.opalab.features.jwt.dtos.AvaliarJwtDto;
import br.gov.mt.pjc.opalab.features.jwt.dtos.DecisaoJwtDto;
import br.gov.mt.pjc.opalab.features.jwt.services.JwtService;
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

@Path("/jwt")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "JWT e identidade", description = "O OPA valida o JWT pela JWKS (http.send + io.jwt.decode_verify)")
public class JwtResource {

    @Inject
    JwtService service;

    @POST
    @Path("/avaliar")
    @Operation(summary = "Avaliar data.lab.jwt.decisao com input.authorization = \"Bearer <token>\"")
    public ResultadoDto<DecisaoJwtDto> avaliar(@Valid @NotNull AvaliarJwtDto pedido) {
        return service.avaliar(pedido);
    }
}
