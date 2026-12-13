package br.gov.mt.pjc.opalab.features.opa.dtos;

/** Um erro reportado pelo OPA ao baixar ou ativar um bundle. */
public record ErroBundleDto(String codigo, String mensagem) {
}
