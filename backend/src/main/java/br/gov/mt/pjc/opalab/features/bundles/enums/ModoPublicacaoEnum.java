package br.gov.mt.pjc.opalab.features.bundles.enums;

import lombok.Getter;

@Getter
public enum ModoPublicacaoEnum {
    NORMAL("opa build: compila e assina; um erro de Rego para aqui"),
    SEM_COMPILAR("opa sign + empacotamento pelo backend: o erro de Rego chega ao OPA, que recusa a revisão"),
    ADULTERADO("build assinado e um arquivo alterado depois da assinatura: o OPA recusa (hash não confere)");

    private final String descricao;

    ModoPublicacaoEnum(String descricao) {
        this.descricao = descricao;
    }
}
