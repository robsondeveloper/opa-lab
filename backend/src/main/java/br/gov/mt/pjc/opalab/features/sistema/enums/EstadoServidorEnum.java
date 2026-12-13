package br.gov.mt.pjc.opalab.features.sistema.enums;

import lombok.Getter;

@Getter
public enum EstadoServidorEnum {
    ATIVO("OPA com o bundle ativo e as políticas do lab, OpenFGA com o store lab"),
    DEGRADADO("OPA no ar, mas sem bundle ativo, sem as políticas do lab, ou OpenFGA sem o store lab"),
    INDISPONIVEL("O OPA não respondeu");

    private final String descricao;

    EstadoServidorEnum(String descricao) {
        this.descricao = descricao;
    }
}
