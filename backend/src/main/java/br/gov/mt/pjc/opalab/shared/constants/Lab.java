package br.gov.mt.pjc.opalab.shared.constants;

import java.util.List;

/**
 * Nomes de tudo o que o laboratório cria no OPA e no OpenFGA, e os endereços que aparecem na CLI
 * equivalente. Centralizados aqui para que a preparação, os services e os testes usem exatamente os
 * mesmos identificadores.
 */
public final class Lab {

    private Lab() {
    }

    // Endereços do HOST (usados na CLI equivalente, para o aluno colar e repetir)
    public static final String OPA_HOST = "http://localhost:28181";
    public static final String OPENFGA_HOST = "http://localhost:38082";
    public static final String BACKEND_HOST = "http://localhost:28380";

    // Containers, rede e imagens (tags fixas, iguais às do compose)
    public static final String CONTAINER_OPA = "opa-lab-opa";
    public static final String REDE = "opa-lab_default";
    public static final String IMAGEM_OPA = "openpolicyagent/opa:1.23.2";
    public static final String IMAGEM_FGA = "openfga/cli:v0.9.0";
    /** A CLI do OpenFGA roda num container na rede do compose: nada para instalar no host. */
    public static final String FGA = "docker run --rm --network " + REDE + " " + IMAGEM_FGA;
    public static final String FGA_API_URL = "http://openfga:38082";

    // Políticas gravadas pela API REST (fora das raízes do bundle)
    public static final String POLITICA_REGO = "lab-rego";
    public static final String POLITICA_API = "lab-api";
    public static final String POLITICA_JWT = "lab-jwt";
    public static final String POLITICA_FILTROS = "lab-filtros";
    public static final List<String> POLITICAS = List.of(POLITICA_REGO, POLITICA_API, POLITICA_JWT, POLITICA_FILTROS);
    /** Políticas que o aluno edita nos módulos: o preparar só as cria quando faltam. */
    public static final List<String> POLITICAS_EDITAVEIS = List.of(POLITICA_REGO, POLITICA_FILTROS);

    // Documentos de dados gravados pela API (push)
    public static final String DADOS = "lab/dados";
    public static final String CONFIG = "lab/config";

    // Bundle
    public static final String BUNDLE = "lab";
    public static final List<String> RAIZES_BUNDLE = List.of("lab/bundle", "system/log");

    // OpenFGA
    public static final String STORE = "lab";

    // Mini-emissor
    public static final String AUDIENCIA = "lab-api";
    public static final String AZP = "lab-spa";

    // Prefixo dos objetos criados pelos testes
    public static final String PREFIXO_TESTE = "teste-";

    /** Personas dos roteiros (os mesmos nomes do keycloak-lab). */
    public static final List<Persona> PERSONAS = List.of(
            new Persona("ana", List.of("gerente"), "gerencia", "Gerente: lê e cancela qualquer pedido, a qualquer hora"),
            new Persona("bruno", List.of("vendedor"), "vendas", "Vendedor: lê os pedidos do seu departamento e cancela só no horário comercial"),
            new Persona("carla", List.of("cliente"), null, "Cliente: lê só os próprios pedidos e cria novos"));

    public static Persona persona(String usuario) {
        return PERSONAS.stream().filter(p -> p.usuario().equals(usuario)).findFirst().orElse(null);
    }

    public record Persona(String usuario, List<String> papeis, String departamento, String descricao) {
    }
}
