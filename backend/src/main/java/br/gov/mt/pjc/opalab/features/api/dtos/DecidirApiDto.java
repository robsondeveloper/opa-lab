package br.gov.mt.pjc.opalab.features.api.dtos;

import br.gov.mt.pjc.opalab.shared.constants.Padroes;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DecidirApiDto {
    @NotBlank(message = "Escolha a persona")
    @Pattern(regexp = Padroes.PERSONA, message = Padroes.MENSAGEM_PERSONA)
    private String usuario;

    @NotBlank(message = "Escolha o método")
    @Pattern(regexp = Padroes.METODO, message = "Método deve ser GET, POST, PUT ou DELETE")
    private String metodo;

    @NotBlank(message = "Informe o caminho")
    @Pattern(regexp = Padroes.CAMINHO_LOJA, message = Padroes.MENSAGEM_CAMINHO_LOJA)
    private String caminho;

    @Min(value = 0, message = "hora entre 0 e 23")
    @Max(value = 23, message = "hora entre 0 e 23")
    private int hora = 10;

    /** Opcionais: só para ver o mascaramento dos decision logs (módulo 8). */
    @Size(max = 100)
    private String senha;
    @Size(max = 30)
    private String cartao;

    private boolean explicar;
    private boolean proveniencia;
}
