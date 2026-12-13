package br.gov.mt.pjc.opalab.features.bundles.dtos;

import br.gov.mt.pjc.opalab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SalvarArquivoDto {
    @NotBlank(message = "Informe o caminho do arquivo")
    @Pattern(regexp = Padroes.ARQUIVO_BUNDLE, message = Padroes.MENSAGEM_ARQUIVO_BUNDLE)
    private String caminho;

    @NotNull(message = "Informe o conteúdo")
    @Size(max = 50000, message = "Arquivo com no máximo 50.000 caracteres")
    private String conteudo;
}
