package br.gov.mt.pjc.opalab.features.testes.resources;

import br.gov.mt.pjc.opalab.features.testes.dtos.FormatacaoDto;
import br.gov.mt.pjc.opalab.features.testes.dtos.ResultadoTestesDto;
import br.gov.mt.pjc.opalab.features.testes.dtos.SaidaProcessoDto;
import br.gov.mt.pjc.opalab.features.testes.services.TestesService;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/testes")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Testes de política", description = "opa test (com cobertura), opa check --strict e opa fmt sobre o bundle")
public class TestesResource {

    @Inject
    TestesService service;

    @POST
    @Path("/executar")
    @Operation(summary = "Rodar a suíte *_test.rego com cobertura (opa test --format json / --coverage)")
    public ResultadoDto<ResultadoTestesDto> executar() {
        return service.executar();
    }

    @POST
    @Path("/check")
    @Operation(summary = "Checar a compilação em modo estrito (opa check --strict)")
    public ResultadoDto<SaidaProcessoDto> check() {
        return service.check();
    }

    @POST
    @Path("/fmt")
    @Operation(summary = "Mostrar o que o formatador mudaria (opa fmt --list e opa fmt <arquivo>)")
    public ResultadoDto<FormatacaoDto> fmt() {
        return service.fmt();
    }
}
