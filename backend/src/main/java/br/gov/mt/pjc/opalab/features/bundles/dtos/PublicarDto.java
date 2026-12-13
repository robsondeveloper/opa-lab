package br.gov.mt.pjc.opalab.features.bundles.dtos;

import br.gov.mt.pjc.opalab.features.bundles.enums.ModoPublicacaoEnum;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PublicarDto {
    /** NORMAL (padrão), SEM_COMPILAR ou ADULTERADO. */
    private ModoPublicacaoEnum modo = ModoPublicacaoEnum.NORMAL;
}
