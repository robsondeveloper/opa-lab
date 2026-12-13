package br.gov.mt.pjc.opalab.features.openfga.dtos;

import br.gov.mt.pjc.opalab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TuplaFgaDto {
    @NotBlank(message = "Informe o usuário (ex.: user:carla)")
    @Pattern(regexp = Padroes.OBJETO_FGA, message = Padroes.MENSAGEM_OBJETO_FGA)
    private String user;

    @NotBlank(message = "Informe a relação")
    @Pattern(regexp = Padroes.RELACAO_FGA, message = Padroes.MENSAGEM_RELACAO_FGA)
    private String relation;

    @NotBlank(message = "Informe o objeto (ex.: document:balanco)")
    @Pattern(regexp = Padroes.OBJETO_FGA, message = Padroes.MENSAGEM_OBJETO_FGA)
    private String object;
}
