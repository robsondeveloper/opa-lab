package br.gov.mt.pjc.opalab.features.api.dtos;

import java.util.List;

/** Persona com o departamento vindo dos dados do OPA (pode ter mudado no módulo 5). */
public record PersonaApiDto(String usuario, List<String> papeis, String departamento, String descricao) {
}
