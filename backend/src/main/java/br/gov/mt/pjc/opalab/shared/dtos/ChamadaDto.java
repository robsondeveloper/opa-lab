package br.gov.mt.pjc.opalab.shared.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Uma chamada feita pelo backend durante a requisição: HTTP ao OPA ou ao OpenFGA, execução do binário
 * {@code opa}, assinatura de um token pelo mini-emissor ou um evento que o OPA enviou ao backend.
 * É o que o terminal do frontend mostra.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChamadaDto {
    public static final String ALVO_OPA = "OPA";
    public static final String ALVO_OPENFGA = "OPENFGA";
    public static final String ALVO_PROCESSO = "PROCESSO";
    public static final String ALVO_EMISSOR = "EMISSOR";
    public static final String ALVO_EVENTO = "EVENTO";

    private String alvo;
    /** Equivalente na CLI (curl, fga, opa via docker run). */
    private String cli;
    /** Verbo HTTP, EXEC (processo), ASSINAR/ROTACIONAR (emissor) ou EVENTO. */
    private String metodo;
    /** Caminho + query no servidor, diretório de trabalho do processo ou kid usado. */
    private String caminho;
    /** Status HTTP, exit code do processo ou null. */
    private Integer status;
    private double duracaoMs;
    private String identidade;
    private List<String> cabecalhos;
    /** Enviado (mascarado e truncado). */
    private String corpo;
    /** Recebido (mascarado e truncado). */
    private String resposta;
    private String erro;
}
