package br.gov.mt.pjc.opalab.features.sistema.dtos;

/** Endereços, personas e comandos prontos para copiar. */
public record CredenciaisDto(java.util.List<EnderecoDto> enderecos, java.util.List<PersonaDto> personas, java.util.List<String> comandos) {
}
