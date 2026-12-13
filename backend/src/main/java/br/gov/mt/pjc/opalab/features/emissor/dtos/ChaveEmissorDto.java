package br.gov.mt.pjc.opalab.features.emissor.dtos;

import java.time.Instant;

/** Uma chave RSA do emissor (só a parte pública aparece na JWKS). */
public record ChaveEmissorDto(String kid, Instant criadaEm, boolean atual) {
}
