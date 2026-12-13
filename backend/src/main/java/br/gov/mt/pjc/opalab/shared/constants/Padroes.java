package br.gov.mt.pjc.opalab.shared.constants;

/** Expressões regulares usadas na validação das entradas. */
public final class Padroes {

    private Padroes() {
    }

    /** Nome de regra Rego: "allow", "estoque_ok". */
    public static final String REGRA = "^[a-z_][a-zA-Z0-9_]{0,63}$";
    public static final String MENSAGEM_REGRA = "Regra inválida: use letras, números e _ (ex.: allow, estoque_ok)";
    /** Usuário de uma persona ou de um token de teste. */
    public static final String USUARIO = "^[a-z][a-z0-9._-]{1,39}$";
    public static final String MENSAGEM_USUARIO = "Usuário inválido: use 2 a 40 minúsculas, números, ponto, _ ou -";
    public static final String PERSONA = "^(ana|bruno|carla)$";
    public static final String MENSAGEM_PERSONA = "Use uma persona do lab: ana, bruno ou carla";
    /** Departamento ou papel: "vendas", "gerente". */
    public static final String NOME = "^[a-z][a-z0-9_-]{1,39}$";
    public static final String MENSAGEM_NOME = "Use 2 a 40 minúsculas, números, _ ou -";
    /** Caminho de recurso da loja: "/pedidos/101". */
    public static final String CAMINHO_LOJA = "^(/[a-z0-9_-]{1,40}){1,4}$";
    public static final String MENSAGEM_CAMINHO_LOJA = "Caminho inválido: ex.: /pedidos/101";
    /** Método HTTP da loja. */
    public static final String METODO = "^(GET|POST|PUT|DELETE)$";
    /** JWT compacto: três partes base64url separadas por ponto. */
    public static final String JWT = "^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]*$";
    public static final String MENSAGEM_JWT = "Cole um JWT completo (três partes separadas por ponto)";
    /** Objeto ou usuário do OpenFGA: "document:balanco", "user:carla", "folder:loja#viewer". */
    public static final String OBJETO_FGA = "^[a-z][a-z0-9_]{0,30}:[a-zA-Z0-9_.-]{1,60}(#[a-z][a-z0-9_]{0,30})?$";
    public static final String MENSAGEM_OBJETO_FGA = "Use tipo:id (ex.: user:carla, document:balanco ou folder:loja#viewer)";
    /** Relação ou tipo do OpenFGA: "viewer", "document". */
    public static final String RELACAO_FGA = "^[a-z][a-z0-9_]{0,30}$";
    public static final String MENSAGEM_RELACAO_FGA = "Use minúsculas, números e _ (ex.: viewer, document)";
    /** Arquivo do bundle editável. */
    public static final String ARQUIVO_BUNDLE = "^(lab/bundle/[a-z0-9_]{1,40}\\.(rego|json)|system/log/[a-z0-9_]{1,40}\\.rego)$";
    public static final String MENSAGEM_ARQUIVO_BUNDLE = "Use lab/bundle/<nome>.rego, lab/bundle/<nome>.json ou system/log/<nome>.rego";
}
