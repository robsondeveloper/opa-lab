package br.gov.mt.pjc.opalab.shared.opa;

import lombok.Getter;

/** O OPA respondeu com erro (4xx/5xx). O manipulador de exceções traduz para o frontend. */
@Getter
public class OpaException extends RuntimeException {

    private final int status;
    private final String caminho;
    /** Código do OPA ("rego_parse_error", "invalid_parameter", "bundle_error"…), quando houver. */
    private final String codigo;

    public OpaException(int status, String mensagem, String caminho, String codigo) {
        super(mensagem);
        this.status = status;
        this.caminho = caminho;
        this.codigo = codigo;
    }
}
