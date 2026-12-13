package br.gov.mt.pjc.opalab.features.dados.dtos;

import br.gov.mt.pjc.opalab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AlterarDepartamentoDto {
    @NotBlank(message = "Informe o departamento")
    @Pattern(regexp = Padroes.NOME, message = "Departamento inválido: " + Padroes.MENSAGEM_NOME)
    private String departamento;
}
