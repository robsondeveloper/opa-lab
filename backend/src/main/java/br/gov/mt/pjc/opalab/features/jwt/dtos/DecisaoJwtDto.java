package br.gov.mt.pjc.opalab.features.jwt.dtos;

import java.util.List;

/** Decisão de data.lab.jwt.decisao: o OPA validou o token pela JWKS e explicou o motivo. */
public record DecisaoJwtDto(boolean allow, List<String> motivos, boolean valido, String usuario, List<String> papeis,
                            String kid, String jwksUrl) {
}
