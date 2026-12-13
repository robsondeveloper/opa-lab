package br.gov.mt.pjc.opalab.features.dados.resources;

import br.gov.mt.pjc.opalab.features.dados.dtos.AlterarDepartamentoDto;
import br.gov.mt.pjc.opalab.features.dados.dtos.ComparacaoFontesDto;
import br.gov.mt.pjc.opalab.features.dados.dtos.CompararFontesDto;
import br.gov.mt.pjc.opalab.features.dados.dtos.DadosLabDto;
import br.gov.mt.pjc.opalab.features.dados.dtos.DepartamentosDto;
import br.gov.mt.pjc.opalab.features.dados.services.DadosService;
import br.gov.mt.pjc.opalab.shared.constants.Padroes;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import io.smallrye.common.annotation.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.Map;

@Path("/dados")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Dados externos", description = "Push pela API, dados no bundle e http.send em tempo de decisão")
public class DadosResource {

    @Inject
    DadosService service;

    @GET
    @Operation(summary = "Base documents (data.lab.dados, data.lab.bundle) × virtual documents (data.lab.api)")
    public ResultadoDto<DadosLabDto> dados() {
        return service.dados();
    }

    @PUT
    @Path("/departamentos/{usuario}")
    @Operation(summary = "Mudar o departamento no RH e replicar ao OPA (PUT /v1/data/lab/dados/departamentos)")
    public ResultadoDto<DepartamentosDto> alterar(
            @PathParam("usuario") @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO) String usuario,
            @Valid @NotNull AlterarDepartamentoDto pedido) {
        return service.alterar(usuario, pedido.getDepartamento());
    }

    @POST
    @Path("/comparar")
    @Operation(summary = "Departamento de um usuário pelas quatro fontes, com a latência de cada avaliação")
    public ResultadoDto<ComparacaoFontesDto> comparar(@Valid @NotNull CompararFontesDto pedido) {
        return service.comparar(pedido.getUsuario());
    }

    @GET
    @Path("/externos/departamentos")
    @Blocking
    @Operation(summary = "Serviço de RH que o http.send consulta (sem envelope; demora 80 ms de propósito)")
    public Map<String, String> externos() {
        return service.externos();
    }
}
