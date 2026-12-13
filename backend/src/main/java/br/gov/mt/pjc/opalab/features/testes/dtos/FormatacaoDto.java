package br.gov.mt.pjc.opalab.features.testes.dtos;

import java.util.List;

/** Resultado do opa fmt: ok = nada a formatar; senão, os arquivos e o que mudaria em cada um. */
public record FormatacaoDto(boolean ok, List<ArquivoFormatadoDto> arquivos, String erro) {
}
