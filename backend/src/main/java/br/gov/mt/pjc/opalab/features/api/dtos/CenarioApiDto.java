package br.gov.mt.pjc.opalab.features.api.dtos;

import br.gov.mt.pjc.opalab.shared.dtos.PedidoDto;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

/** Personas, pedidos, departamentos e horário comercial (data.lab.dados). */
public record CenarioApiDto(List<PersonaApiDto> personas, List<PedidoDto> pedidos, Map<String, String> departamentos,
                            JsonNode horario) {
}
