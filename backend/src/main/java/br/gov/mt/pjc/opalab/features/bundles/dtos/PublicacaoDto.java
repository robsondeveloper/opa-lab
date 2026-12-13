package br.gov.mt.pjc.opalab.features.bundles.dtos;

import java.util.List;

/** Uma revisão publicada pelo servidor de bundles. */
public record PublicacaoDto(String revisao, String modo, String quando, int tamanhoBytes, boolean assinado,
                            List<String> arquivos, String mensagem) {
}
