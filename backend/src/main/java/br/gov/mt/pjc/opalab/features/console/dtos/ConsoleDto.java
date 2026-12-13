package br.gov.mt.pjc.opalab.features.console.dtos;

import tools.jackson.databind.JsonNode;

/** Resposta crua do OPA ou do OpenFGA (JSON, ou texto como string) e a mensagem de erro, se houver. */
public record ConsoleDto(int status, JsonNode resposta, String erro) {
}
