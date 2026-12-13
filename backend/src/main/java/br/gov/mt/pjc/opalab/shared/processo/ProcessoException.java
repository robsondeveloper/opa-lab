package br.gov.mt.pjc.opalab.shared.processo;

import lombok.Getter;

/** O binário opa não existe, não terminou a tempo ou falhou de um jeito inesperado. */
@Getter
public class ProcessoException extends RuntimeException {

    /** 503 (binário ausente), 504 (timeout) ou 400 (o processo recusou a entrada). */
    private final int status;

    public ProcessoException(int status, String mensagem) {
        super(mensagem);
        this.status = status;
    }
}
