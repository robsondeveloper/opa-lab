package br.gov.mt.pjc.opalab.features.bundles.dtos;

import br.gov.mt.pjc.opalab.features.opa.dtos.StatusBundleDto;
import tools.jackson.databind.JsonNode;

import java.util.List;

/** Espaço de trabalho, manifesto, revisão publicada × ativa e histórico de publicações. */
public record EstadoBundleDto(List<ArquivoBundleDto> arquivos, JsonNode manifesto, String revisaoPublicada,
                              String revisaoAtiva, List<PublicacaoDto> publicacoes, StatusBundleDto status,
                              long consultasDoOpa) {
}
