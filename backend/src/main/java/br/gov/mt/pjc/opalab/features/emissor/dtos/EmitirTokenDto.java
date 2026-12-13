package br.gov.mt.pjc.opalab.features.emissor.dtos;

import br.gov.mt.pjc.opalab.shared.constants.Padroes;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/** Pedido de token de teste: qualquer usuário, papéis e audiência (é um laboratório). */
@Getter
@Setter
@NoArgsConstructor
public class EmitirTokenDto {
    @NotBlank(message = "Informe o usuário")
    @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO)
    private String usuario;

    @Size(max = 10, message = "No máximo 10 papéis")
    private List<@Pattern(regexp = Padroes.NOME, message = "Papel inválido: " + Padroes.MENSAGEM_NOME) String> papeis = new ArrayList<>();

    @Pattern(regexp = Padroes.NOME, message = "Departamento inválido: " + Padroes.MENSAGEM_NOME)
    private String departamento;

    @Size(max = 60, message = "aud com no máximo 60 caracteres")
    @Pattern(regexp = "^[A-Za-z0-9:._/-]*$", message = "aud inválida: use letras, números e : . _ / -")
    private String aud;

    @Min(value = 1, message = "ttlSegundos deve ser pelo menos 1")
    @Max(value = 86400, message = "ttlSegundos deve ser no máximo 86400 (1 dia)")
    private int ttlSegundos = 300;
}
