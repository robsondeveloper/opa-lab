package br.gov.mt.pjc.opalab.features.bundles.resources;

import br.gov.mt.pjc.opalab.features.bundles.dtos.ArquivoBundleDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.AvaliacaoBundleDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.AvaliarBundleDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.EstadoBundleDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.PublicacaoDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.PublicarDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.SalvarArquivoDto;
import br.gov.mt.pjc.opalab.features.bundles.services.BundleApiService;
import br.gov.mt.pjc.opalab.features.opa.dtos.StatusBundleDto;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/bundle")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Bundle", description = "Espaço de trabalho do bundle, publicação de revisões e status no OPA")
public class BundleResource {

    @Inject
    BundleApiService service;

    @GET
    @Operation(summary = "Arquivos, manifesto, revisão publicada × ativa (GET /v1/status do OPA)")
    public ResultadoDto<EstadoBundleDto> estado() {
        return service.estado();
    }

    @PUT
    @Path("/arquivos")
    @Operation(summary = "Salvar um arquivo do espaço de trabalho (não publica)")
    public ResultadoDto<ArquivoBundleDto> salvar(@Valid @NotNull SalvarArquivoDto pedido) {
        return service.salvar(pedido);
    }

    @POST
    @Path("/restaurar")
    @Operation(summary = "Voltar o espaço de trabalho aos arquivos originais (não publica)")
    public ResultadoDto<EstadoBundleDto> restaurar() {
        return service.restaurar();
    }

    @POST
    @Path("/publicar")
    @Operation(summary = "Publicar uma revisão nova (opa build -b ... --signing-key ... --revision ...)")
    public ResultadoDto<PublicacaoDto> publicar(@Valid PublicarDto pedido) {
        return service.publicar(pedido == null ? new PublicarDto() : pedido);
    }

    @GET
    @Path("/status")
    @Operation(summary = "Status do bundle no OPA (GET /v1/status)")
    public ResultadoDto<StatusBundleDto> status() {
        return service.status();
    }

    @POST
    @Path("/avaliar")
    @Operation(summary = "Avaliar data.lab.bundle.loja.resumo com provenance=true (qual revisão decidiu)")
    public ResultadoDto<AvaliacaoBundleDto> avaliar(@Valid @NotNull AvaliarBundleDto pedido) {
        return service.avaliar(pedido);
    }

    @GET
    @Path("/espaco.tar.gz")
    @Produces("application/gzip")
    @Operation(summary = "Espaço de trabalho como .tar.gz, sem assinatura (para repetir os comandos na CLI)")
    public Response espaco() {
        return Response.ok(service.espacoTarGz())
                .header("Content-Disposition", "attachment; filename=\"bundle-espaco.tar.gz\"").build();
    }
}
