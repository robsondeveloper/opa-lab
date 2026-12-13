package br.gov.mt.pjc.opalab.features.jwt.dtos;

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
public class AvaliarJwtDto {
    @NotBlank(message = "Cole ou emita um token")
    @Size(max = 16000)
    @Pattern(regexp = Padroes.JWT, message = Padroes.MENSAGEM_JWT)
    private String token;

    @Pattern(regexp = Padroes.METODO, message = "Método deve ser GET, POST, PUT ou DELETE")
    private String metodo = "GET";

    @Pattern(regexp = Padroes.CAMINHO_LOJA, message = Padroes.MENSAGEM_CAMINHO_LOJA)
    private String caminho = "/pedidos/101";
}
