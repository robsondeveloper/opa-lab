package br.gov.mt.pjc.opalab.features.console.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ConsoleRequestDto {
    @NotBlank(message = "Escolha o servidor")
    @Pattern(regexp = "^(OPA|OPENFGA)$", message = "Servidor deve ser OPA ou OPENFGA")
    private String alvo = "OPA";

    @NotBlank(message = "Escolha o método")
    @Pattern(regexp = "^(GET|POST|PUT|PATCH|DELETE)$", message = "Método deve ser GET, POST, PUT, PATCH ou DELETE")
    private String metodo;

    @NotBlank(message = "Informe o caminho")
    @Size(max = 500, message = "Caminho com no máximo 500 caracteres")
    @Pattern(regexp = "^/[A-Za-z0-9._~!$&'()*+,;=:@%/?{}-]*$", message = "Caminho inválido: comece com / (ex.: /v1/data/lab?pretty=true)")
    private String caminho;

    /** JSON; para PUT /v1/policies/<id> no OPA, o texto Rego. */
    @Size(max = 100000, message = "Corpo com no máximo 100.000 caracteres")
    private String corpo;
}
