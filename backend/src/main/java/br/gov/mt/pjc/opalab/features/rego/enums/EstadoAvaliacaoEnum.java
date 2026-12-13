package br.gov.mt.pjc.opalab.features.rego.enums;

import lombok.Getter;
import tools.jackson.databind.JsonNode;

/** Os estados de uma decisão em Rego: indefinido NÃO é falso. */
@Getter
public enum EstadoAvaliacaoEnum {
    PERMITIDO("A regra deu true"),
    NEGADO("A regra deu false (normalmente pelo default)"),
    INDEFINIDO("Nenhuma regra casou e não há default: a resposta não tem result"),
    VALOR("A regra devolveu um valor que não é booleano (conjunto, objeto, número…)");

    private final String descricao;

    EstadoAvaliacaoEnum(String descricao) {
        this.descricao = descricao;
    }

    public static EstadoAvaliacaoEnum de(JsonNode resultado) {
        if (resultado == null || resultado.isMissingNode()) {
            return INDEFINIDO;
        }
        if (resultado.isBoolean()) {
            return resultado.asBoolean() ? PERMITIDO : NEGADO;
        }
        return VALOR;
    }
}
