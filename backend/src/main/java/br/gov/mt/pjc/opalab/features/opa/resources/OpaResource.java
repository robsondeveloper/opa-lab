package br.gov.mt.pjc.opalab.features.opa.resources;

import br.gov.mt.pjc.opalab.features.bundles.dtos.PublicacaoDto;
import br.gov.mt.pjc.opalab.features.bundles.services.BundleService;
import br.gov.mt.pjc.opalab.features.opa.dtos.EventoOpaDto;
import br.gov.mt.pjc.opalab.features.opa.services.ReceptorOpa;
import io.smallrye.mutiny.Multi;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestStreamElementType;
import tools.jackson.databind.JsonNode;

/**
 * O que o OPA consome: o bundle (com ETag = revisão), o receptor de decision logs e de status.
 * E o SSE que repassa tudo isso ao navegador. Sem envelope: é o formato que o OPA espera.
 */
@Path("/opa")
@ApplicationScoped
@Tag(name = "OPA → backend", description = "Servidor de bundles e receptor de decision logs e status (consumidos pelo OPA)")
public class OpaResource {

    @Inject
    BundleService bundles;

    @Inject
    ReceptorOpa receptor;

    @GET
    @Path("/bundles/lab.tar.gz")
    @Produces("application/gzip")
    @Operation(summary = "Bundle assinado da revisão publicada; If-None-Match igual ao ETag → 304")
    public Response bundle(@HeaderParam("If-None-Match") String seNenhumIgual) {
        PublicacaoDto publicada = bundles.publicada();
        if (publicada == null) {
            return Response.status(Response.Status.SERVICE_UNAVAILABLE).type(MediaType.TEXT_PLAIN)
                    .entity("o bundle inicial ainda está sendo montado").build();
        }
        String etag = "\"" + publicada.revisao() + "\"";
        if (seNenhumIgual != null && (seNenhumIgual.equals(etag) || seNenhumIgual.equals(publicada.revisao()))) {
            receptor.registrarDownload(seNenhumIgual, 304, publicada.revisao(), 0);
            return Response.notModified().header("ETag", etag).build();
        }
        byte[] bytes = bundles.bytesPublicados();
        receptor.registrarDownload(seNenhumIgual, 200, publicada.revisao(), bytes.length);
        return Response.ok(bytes).header("ETag", etag).build();
    }

    @POST
    @Path("/logs")
    @Consumes(MediaType.WILDCARD)
    @Operation(summary = "Receber um lote de decision logs (array JSON, gzip)")
    public Response logs(byte[] corpo) {
        receptor.receberLogs(corpo);
        return Response.noContent().build();
    }

    @POST
    @Path("/status")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Receber o status do OPA (bundles, plugins, decision logs)")
    public Response status(JsonNode corpo) {
        receptor.receberStatus(corpo);
        return Response.ok().build();
    }

    @GET
    @Path("/eventos")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestStreamElementType(MediaType.APPLICATION_JSON)
    @Operation(summary = "Fluxo SSE com os eventos do OPA (curl -sN http://localhost:28380/v1/opa/eventos)")
    public Multi<EventoOpaDto> eventos() {
        return receptor.fluxo();
    }
}
