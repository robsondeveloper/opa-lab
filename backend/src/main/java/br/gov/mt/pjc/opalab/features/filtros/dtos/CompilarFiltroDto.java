package br.gov.mt.pjc.opalab.features.filtros.dtos;

import br.gov.mt.pjc.opalab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CompilarFiltroDto {
    @NotBlank(message = "Escolha a persona")
    @Pattern(regexp = Padroes.PERSONA, message = Padroes.MENSAGEM_PERSONA)
    private String usuario;

    /** Opcional: grava lab-filtros antes de compilar. */
    @Size(max = 20000, message = "Política com no máximo 20.000 caracteres")
    private String politica;
}
