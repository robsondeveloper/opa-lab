package br.gov.mt.pjc.opalab.features.emissor.dtos;

import java.util.List;

/** Estado do emissor: issuer, URL da JWKS que o OPA usa e as chaves publicadas. */
public record ChavesEmissorDto(String issuer, String jwksUrlInterna, String kidAtual, List<ChaveEmissorDto> chaves) {
}
