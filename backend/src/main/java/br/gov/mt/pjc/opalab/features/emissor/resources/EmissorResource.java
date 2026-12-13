package br.gov.mt.pjc.opalab.features.emissor.resources;

import br.gov.mt.pjc.opalab.features.emissor.dtos.ChavesEmissorDto;
import br.gov.mt.pjc.opalab.features.emissor.dtos.EmitirTokenDto;
import br.gov.mt.pjc.opalab.features.emissor.dtos.TokenEmitidoDto;
import br.gov.mt.pjc.opalab.features.emissor.services.EmissorService;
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

@Path("/emissor")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Emissor", description = "Mini-emissor de JWT no layout do Keycloak (para o OPA validar via JWKS)")
public class EmissorResource {

    @Inject
    EmissorService service;

    @GET
    @Path("/jwks.json")
    @Operation(summary = "JWKS crua, sem envelope: consumida pelo http.send da política lab.jwt (curl -s http://localhost:28380/v1/emissor/jwks.json)")
    public String jwks() {
        return service.jwks();
    }

    @GET
    @Path("/chaves")
    @Operation(summary = "Issuer, URL interna da JWKS e chaves publicadas")
    public ResultadoDto<ChavesEmissorDto> chaves() {
        return service.chaves();
    }

    @POST
    @Path("/tokens")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Emitir um JWT RS256 de teste (curl -X POST http://localhost:28380/v1/emissor/tokens -d '{...}')")
    public ResultadoDto<TokenEmitidoDto> emitir(@Valid @NotNull EmitirTokenDto pedido) {
        return service.emitir(pedido);
    }

    @POST
    @Path("/chaves/rotacionar")
    @Operation(summary = "Gerar um par RSA novo (novo kid); a chave anterior continua na JWKS")
    public ResultadoDto<ChavesEmissorDto> rotacionar() {
        return service.rotacionar();
    }
}
