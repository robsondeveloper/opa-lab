package br.gov.mt.pjc.opalab.features.openfga.resources;

import br.gov.mt.pjc.opalab.features.openfga.dtos.CheckFgaDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.EstadoOpenFgaDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ExpandirDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ExpansaoFgaDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ListaFgaDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ListarObjetosDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.ListarUsuariosDto;
import br.gov.mt.pjc.opalab.features.openfga.dtos.TuplaFgaDto;
import br.gov.mt.pjc.opalab.features.openfga.services.OpenFgaService;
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

@Path("/openfga")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "ReBAC com OpenFGA", description = "Tuplas, check, list-objects, list-users e expand no store lab")
public class OpenFgaResource {

    @Inject
    OpenFgaService service;

    @GET
    @Operation(summary = "Modelo (DSL) e tuplas do store lab")
    public ResultadoDto<EstadoOpenFgaDto> estado() {
        return service.estado();
    }

    @POST
    @Path("/tuplas")
    @Operation(summary = "Gravar uma tupla (POST /stores/{id}/write com writes)")
    public ResultadoDto<EstadoOpenFgaDto> escrever(@Valid @NotNull TuplaFgaDto tupla) {
        return service.escrever(tupla);
    }

    @POST
    @Path("/tuplas/remover")
    @Operation(summary = "Remover uma tupla (POST /stores/{id}/write com deletes)")
    public ResultadoDto<EstadoOpenFgaDto> remover(@Valid @NotNull TuplaFgaDto tupla) {
        return service.remover(tupla);
    }

    @POST
    @Path("/check")
    @Operation(summary = "O usuário tem a relação com o objeto? (POST /stores/{id}/check)")
    public ResultadoDto<CheckFgaDto> check(@Valid @NotNull TuplaFgaDto tupla) {
        return service.check(tupla);
    }

    @POST
    @Path("/list-objects")
    @Operation(summary = "Quais objetos de um tipo o usuário alcança? (POST /stores/{id}/list-objects)")
    public ResultadoDto<ListaFgaDto> listarObjetos(@Valid @NotNull ListarObjetosDto pedido) {
        return service.listarObjetos(pedido);
    }

    @POST
    @Path("/list-users")
    @Operation(summary = "Quem tem a relação com o objeto? (POST /stores/{id}/list-users)")
    public ResultadoDto<ListaFgaDto> listarUsuarios(@Valid @NotNull ListarUsuariosDto pedido) {
        return service.listarUsuarios(pedido);
    }

    @POST
    @Path("/expand")
    @Operation(summary = "Por que? Árvore de usersets da relação (POST /stores/{id}/expand, seguido em profundidade)")
    public ResultadoDto<ExpansaoFgaDto> expandir(@Valid @NotNull ExpandirDto pedido) {
        return service.expandir(pedido);
    }
}
