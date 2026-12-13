package br.gov.mt.pjc.opalab.features.rego.dtos;

import br.gov.mt.pjc.opalab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
@NoArgsConstructor
public class AvaliarRegoDto {
    @NotBlank(message = "Escreva a política")
    @Size(max = 20000, message = "Política com no máximo 20.000 caracteres")
    private String politica;

    @NotNull(message = "Informe o input (um objeto JSON)")
    private JsonNode input;

    @Pattern(regexp = Padroes.REGRA, message = Padroes.MENSAGEM_REGRA)
    private String regra = "allow";
}
