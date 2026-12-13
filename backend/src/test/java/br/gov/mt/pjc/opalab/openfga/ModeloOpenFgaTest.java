package br.gov.mt.pjc.opalab.openfga;

import br.gov.mt.pjc.opalab.shared.util.RecursosUtils;
import dev.openfga.language.DslToJsonTransformer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * O modelo existe em dois formatos: model.fga (DSL, para ler e para a CLI fga) e model.json (o que a API
 * HTTP recebe). Este teste garante que os dois não se afastam: mudou um, regenere o outro com
 * fga model transform --file model.fga.
 */
class ModeloOpenFgaTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void modeloJsonDeveSerATraducaoDoModeloFga() throws Exception {
        String dsl = RecursosUtils.texto("openfga/model.fga");
        JsonNode esperado = limpar(json.readTree(new DslToJsonTransformer().transform(dsl)));
        JsonNode versionado = limpar(json.readTree(RecursosUtils.texto("openfga/model.json")));
        assertEquals(esperado, versionado);
    }

    /** O transformador escreve os campos nulos e os objetos vazios; o fga model transform os omite. */
    private static JsonNode limpar(JsonNode no) {
        if (no instanceof ObjectNode objeto) {
            for (String campo : List.copyOf(objeto.propertyNames())) {
                JsonNode valor = limpar(objeto.get(campo));
                if (valor.isNull() || (!"this".equals(campo) && valor.isObject() && valor.isEmpty())) {
                    objeto.remove(campo);
                } else {
                    objeto.set(campo, valor);
                }
            }
        } else if (no instanceof ArrayNode lista) {
            for (int i = 0; i < lista.size(); i++) {
                lista.set(i, limpar(lista.get(i)));
            }
        }
        return no;
    }
}
