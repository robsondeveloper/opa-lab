package br.gov.mt.pjc.opalab.core.config;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Info;

/**
 * Define o prefixo {@code /v1} para todos os recursos REST e os metadados do Swagger.
 * As chamadas mostradas no terminal usam os caminhos de cada servidor: {@code /v1/data/...} no OPA
 * (porta 28181; a API do OPA também é versionada com /v1) e {@code /stores/...} no OpenFGA (porta 38082).
 */
@ApplicationPath("/v1")
@OpenAPIDefinition(info = @Info(
        title = "OPA Lab API",
        version = "1.0",
        description = "API didática para aprender OPA (Rego) e OpenFGA: cada resposta mostra as chamadas feitas aos servidores."))
public class OpenApiConfig extends Application {
}
