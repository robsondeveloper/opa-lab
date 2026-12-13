package br.gov.mt.pjc.opalab.features.testes.services;

import br.gov.mt.pjc.opalab.features.bundles.services.BundleService;
import br.gov.mt.pjc.opalab.features.bundles.dtos.ArquivoBundleDto;
import br.gov.mt.pjc.opalab.features.testes.dtos.ArquivoFormatadoDto;
import br.gov.mt.pjc.opalab.features.testes.dtos.CoberturaArquivoDto;
import br.gov.mt.pjc.opalab.features.testes.dtos.CoberturaDto;
import br.gov.mt.pjc.opalab.features.testes.dtos.FormatacaoDto;
import br.gov.mt.pjc.opalab.features.testes.dtos.ResultadoTestesDto;
import br.gov.mt.pjc.opalab.features.testes.dtos.SaidaProcessoDto;
import br.gov.mt.pjc.opalab.features.testes.dtos.TesteDto;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.processo.ExecutorProcessos;
import br.gov.mt.pjc.opalab.shared.processo.ProcessoException;
import br.gov.mt.pjc.opalab.shared.processo.ResultadoProcesso;
import br.gov.mt.pjc.opalab.shared.util.CliUtils;
import br.gov.mt.pjc.opalab.shared.util.DiffUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Módulo 6: o ciclo de qualidade de código aplicado às políticas, rodando o binário opa sobre o espaço
 * de trabalho do bundle: {@code opa test} (com cobertura), {@code opa check --strict} e {@code opa fmt}.
 */
@ApplicationScoped
public class TestesService {

    /** A CLI monta ./bundle e usa o mesmo caminho relativo que o backend (os caminhos da saída batem). */
    private static final String VOLUME = "-v \"$PWD/bundle:/w/bundle\" -w /w";

    @Inject
    ExecutorProcessos executor;

    @Inject
    BundleService bundles;

    @Inject
    RegistroChamadas registro;

    @Inject
    JsonMapper json;

    public ResultadoDto<ResultadoTestesDto> executar() {
        Path dir = executor.novoDiretorio();
        try {
            bundles.gravarEspaco(dir);
            // exit 2 = algum teste falhou (faz parte do fluxo normal)
            ResultadoProcesso testes = rodar(dir, "test --format json bundle", Set.of(2));
            JsonNode lista = ler(testes);
            if (!lista.isArray()) {
                throw new ProcessoException(400, "O opa test não conseguiu rodar a suíte: " + testes.tudo().strip());
            }
            List<TesteDto> resultados = new ArrayList<>();
            for (JsonNode teste : lista.values()) {
                boolean ok = !teste.path("fail").asBoolean(false) && !teste.has("error");
                String falha = null;
                if (teste.has("error")) {
                    falha = teste.path("error").path("message").asString(teste.path("error").toString());
                } else if (!ok) {
                    falha = "a regra não deu true" + (teste.has("output") ? ": " + teste.path("output").asString() : "");
                }
                resultados.add(new TesteDto(teste.path("package").asString(), teste.path("name").asString(), ok,
                        Math.round(teste.path("duration").asLong() / 10_000.0) / 100.0, falha));
            }
            ResultadoProcesso cobertura = rodar(dir, "test --coverage --format json bundle", Set.of(2));
            int falhas = (int) resultados.stream().filter(t -> !t.ok()).count();
            return registro.resultado(new ResultadoTestesDto(falhas == 0, resultados.size(), falhas, resultados, cobertura(ler(cobertura))));
        } finally {
            executor.apagar(dir);
        }
    }

    public ResultadoDto<SaidaProcessoDto> check() {
        return registro.resultado(simples("check --strict bundle"));
    }

    /**
     * opa fmt --list mostra os arquivos que mudariam; opa fmt &lt;arquivo&gt; imprime o texto formatado e o
     * backend monta um diff de linhas (o --diff do OPA é por palavra e colorido).
     */
    public ResultadoDto<FormatacaoDto> fmt() {
        Path dir = executor.novoDiretorio();
        try {
            bundles.gravarEspaco(dir);
            ResultadoProcesso lista = rodar(dir, "fmt --list bundle", Set.of(1, 2));
            if (!lista.sucesso()) {
                return registro.resultado(new FormatacaoDto(false, List.of(), lista.tudo().strip()));
            }
            List<ArquivoFormatadoDto> arquivos = new ArrayList<>();
            for (String arquivo : lista.saida().strip().lines().filter(l -> !l.isBlank()).toList()) {
                ResultadoProcesso formatado = rodar(dir, "fmt " + arquivo, Set.of());
                String original = bundles.arquivos().stream()
                        .filter(a -> ("bundle/" + a.caminho()).equals(arquivo)).map(ArquivoBundleDto::conteudo).findFirst().orElse("");
                arquivos.add(new ArquivoFormatadoDto(arquivo.replaceFirst("^bundle/", ""), DiffUtils.diff(original, formatado.saida(), 2)));
            }
            return registro.resultado(new FormatacaoDto(arquivos.isEmpty(), arquivos, null));
        } finally {
            executor.apagar(dir);
        }
    }

    private SaidaProcessoDto simples(String argumentos) {
        Path dir = executor.novoDiretorio();
        try {
            bundles.gravarEspaco(dir);
            ResultadoProcesso resultado = rodar(dir, argumentos, Set.of(1, 2));
            String saida = resultado.tudo().strip();
            return new SaidaProcessoDto(resultado.sucesso(), resultado.codigoSaida(), saida.isEmpty() ? null : saida);
        } finally {
            executor.apagar(dir);
        }
    }

    private ResultadoProcesso rodar(Path dir, String argumentos, Set<Integer> aceitas) {
        String cli = CliUtils.baixarEspaco() + " && " + CliUtils.opaDocker(VOLUME, argumentos);
        return executor.executar(dir, List.of(argumentos.split(" ")), cli, bundles.descreverEspaco(), aceitas);
    }

    private JsonNode ler(ResultadoProcesso resultado) {
        try {
            return json.readTree(resultado.saida());
        } catch (JacksonException e) {
            return json.missingNode();
        }
    }

    /** {"files": {"bundle/lab/bundle/loja.rego": {"coverage": 65.2, "not_covered": [{"start": {"row": 16}, "end": {"row": 17}}]}}} */
    private static CoberturaDto cobertura(JsonNode relatorio) {
        List<CoberturaArquivoDto> arquivos = new ArrayList<>();
        for (Map.Entry<String, JsonNode> arquivo : relatorio.path("files").properties()) {
            if (arquivo.getKey().endsWith("_test.rego")) {
                continue;
            }
            Set<Integer> linhas = new TreeSet<>();
            for (JsonNode faixa : arquivo.getValue().path("not_covered").values()) {
                for (int linha = faixa.path("start").path("row").asInt(); linha <= faixa.path("end").path("row").asInt(); linha++) {
                    linhas.add(linha);
                }
            }
            JsonNode percentual = arquivo.getValue().path("coverage");
            arquivos.add(new CoberturaArquivoDto(arquivo.getKey().replaceFirst("^bundle/", ""),
                    percentual.isNumber() ? arredondar(percentual.asDouble()) : (linhas.isEmpty() ? null : 0.0), List.copyOf(linhas)));
        }
        JsonNode total = relatorio.path("coverage");
        return new CoberturaDto(total.isNumber() ? arredondar(total.asDouble()) : null, arquivos);
    }

    private static double arredondar(double valor) {
        return Math.round(valor * 10) / 10.0;
    }
}
