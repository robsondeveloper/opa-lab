package br.gov.mt.pjc.opalab.features.dados.services;

import br.gov.mt.pjc.opalab.shared.util.RecursosUtils;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Faz o papel de um sistema de RH (a fonte da verdade dos departamentos) que o OPA consulta por
 * {@code http.send}. Vive em memória no backend; mudar o departamento pelo módulo 5 muda aqui e é
 * replicado para o OPA por push. O bundle só muda quando alguém publica uma revisão.
 */
@ApplicationScoped
public class ServicoRh {

    @Inject
    JsonMapper json;

    private final Map<String, String> departamentos = new ConcurrentHashMap<>();

    @PostConstruct
    void carregar() {
        restaurar();
    }

    public void restaurar() {
        departamentos.clear();
        json.readTree(RecursosUtils.texto("dados/dados.json")).path("departamentos").properties()
                .forEach(e -> departamentos.put(e.getKey(), e.getValue().asString()));
    }

    public Map<String, String> departamentos() {
        return new LinkedHashMap<>(departamentos);
    }

    public void alterar(String usuario, String departamento) {
        departamentos.put(usuario, departamento);
    }
}
