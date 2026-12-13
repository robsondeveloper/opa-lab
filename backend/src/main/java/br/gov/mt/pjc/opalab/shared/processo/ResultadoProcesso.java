package br.gov.mt.pjc.opalab.shared.processo;

/** Saída de uma execução do binário opa. */
public record ResultadoProcesso(int codigoSaida, String saida, String erros, double duracaoMs) {

    public boolean sucesso() {
        return codigoSaida == 0;
    }

    /** stdout seguido do stderr (o que o aluno veria no terminal). */
    public String tudo() {
        if (erros == null || erros.isBlank()) {
            return saida;
        }
        if (saida == null || saida.isBlank()) {
            return erros;
        }
        return saida + "\n" + erros;
    }
}
