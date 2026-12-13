package br.gov.mt.pjc.opalab.features.sistema.services;

import br.gov.mt.pjc.opalab.features.bundles.dtos.PublicacaoDto;
import br.gov.mt.pjc.opalab.features.bundles.services.BundleService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

/**
 * Pronto quando o bundle inicial existe: é o que o OPA precisa para subir (ele depende do backend).
 * O backend não depende do OPA para ficar UP. GET /q/health/ready
 */
@Readiness
@ApplicationScoped
public class BundleProntoHealthCheck implements HealthCheck {

    @Inject
    BundleService bundles;

    @Override
    public HealthCheckResponse call() {
        PublicacaoDto publicada = bundles.publicada();
        return HealthCheckResponse.named("bundle")
                .status(publicada != null)
                .withData("revisao", publicada == null ? "nenhuma" : publicada.revisao())
                .build();
    }
}
