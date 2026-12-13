package br.gov.mt.pjc.opalab.shared.openfga;

import lombok.Getter;

/** O OpenFGA respondeu com erro, ou o store lab não existe. */
@Getter
public class OpenFgaException extends RuntimeException {

    private final int status;
    private final String caminho;
    private final String codigo;

    public OpenFgaException(int status, String mensagem, String caminho, String codigo) {
        super(mensagem);
        this.status = status;
        this.caminho = caminho;
        this.codigo = codigo;
    }
}
