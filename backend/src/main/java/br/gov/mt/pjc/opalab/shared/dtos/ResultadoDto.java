package br.gov.mt.pjc.opalab.shared.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Envelope didático: além dos dados, devolve cada chamada feita ao OPA, ao OpenFGA e ao binário
 * {@code opa}, e a duração total da requisição.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoDto<T> {
    private T dados;
    private List<ChamadaDto> chamadas;
    private double duracaoMs;
}
