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
public class CompararFontesDto {
    @NotBlank(message = "Informe o usuário")
    @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO)
    private String usuario = "bruno";
}
