package br.gov.mt.pjc.opalab.features.sistema.services;

import br.gov.mt.pjc.opalab.features.bundles.dtos.PublicacaoDto;
import br.gov.mt.pjc.opalab.features.bundles.services.BundleService;
import br.gov.mt.pjc.opalab.features.emissor.services.EmissorService;
import br.gov.mt.pjc.opalab.features.opa.dtos.StatusBundleDto;
import br.gov.mt.pjc.opalab.features.opa.services.ReceptorOpa;
import br.gov.mt.pjc.opalab.features.sistema.dtos.BundleResumoDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.CredenciaisDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.EmissorResumoDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.EnderecoDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.OpaStatusDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.OpenFgaResumoDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.PersonaDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.PoliticaResumoDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.PreparacaoDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.SaudeDto;
import br.gov.mt.pjc.opalab.features.sistema.dtos.StatusDto;
import br.gov.mt.pjc.opalab.features.sistema.enums.EstadoServidorEnum;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.opalab.shared.http.DependenciaIndisponivelException;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.http.Requisicao;
import br.gov.mt.pjc.opalab.shared.http.RespostaHttp;
import br.gov.mt.pjc.opalab.shared.opa.OpaClient;
import br.gov.mt.pjc.opalab.shared.openfga.OpenFgaClient;
import br.gov.mt.pjc.opalab.shared.util.CliUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class SistemaService {

    @Inject
    OpaClient opa;

    @Inject
    OpenFgaClient openfga;

    @Inject
    PreparacaoService preparacao;

    @Inject
    BundleService bundles;

    @Inject
    EmissorService emissor;

    @Inject
    ReceptorOpa receptor;

    @Inject
    RegistroChamadas registro;

    private volatile String versaoConhecida;

    /**
     * Badge: /health?bundles (200 só com o bundle ativo), data.lab.config (o preparar já rodou?) e o store
     * lab no OpenFGA. Nunca falha.
     */
    public ResultadoDto<SaudeDto> saude() {
        long inicio = System.nanoTime();
        try {
            RespostaHttp saude = opa.executar(Requisicao.get("/health?bundles").aceitar(500));
            double latencia = RegistroChamadas.duracaoMs(inicio);
            if (versaoConhecida == null) {
                versaoConhecida = versao();
            }
            List<String> problemas = new ArrayList<>();
            if (!saude.sucesso()) {
                problemas.add("o OPA ainda não ativou o bundle");
            }
            boolean preparado = opa.executar(Requisicao.get("/v1/data/" + Lab.CONFIG)).getJson().has("result");
            if (!preparado) {
                problemas.add("o OPA está sem as políticas e os dados do lab (foi reiniciado?)");
            }
            try {
                if (openfga.localizarStore(true) == null) {
                    problemas.add("o OpenFGA está sem o store lab (ele roda em memória)");
                }
            } catch (RuntimeException e) {
                problemas.add("o OpenFGA não responde");
            }
            if (problemas.isEmpty()) {
                return registro.resultado(new SaudeDto(EstadoServidorEnum.ATIVO.name(), versaoConhecida, latencia,
                        "OPA com o bundle ativo e as políticas do lab; store lab no OpenFGA"));
            }
            return registro.resultado(new SaudeDto(EstadoServidorEnum.DEGRADADO.name(), versaoConhecida, latencia,
                    String.join("; ", problemas) + ": use Preparar"));
        } catch (DependenciaIndisponivelException e) {
            return registro.resultado(new SaudeDto(EstadoServidorEnum.INDISPONIVEL.name(), null,
                    RegistroChamadas.duracaoMs(inicio), e.getMessage()));
        }
    }

    /** Versão do OPA pelo GET /v1/status (labels.version), em silêncio. */
    private String versao() {
        try {
            RespostaHttp resposta = opa.executar(Requisicao.get("/v1/status").silenciosa().aceitar(404, 500));
            String versao = resposta.getJson().path("result").path("labels").path("version").asString(null);
            if (versao == null && receptor.ultimoStatus() != null) {
                versao = receptor.ultimoStatus().versaoOpa();
            }
            return versao;
        } catch (RuntimeException e) {
            return null;
        }
    }

    public ResultadoDto<StatusDto> status() {
        boolean saudavel = opa.exigir(Requisicao.get("/health?bundles").aceitar(500)).sucesso();
        JsonNode statusOpa = opa.exigir(Requisicao.get("/v1/status").aceitar(404, 500)).getJson().path("result");
        StatusBundleDto bundle = statusOpa.isMissingNode() ? receptor.ultimoStatus() : receptor.converterStatus(statusOpa);
        if (bundle != null && bundle.versaoOpa() != null) {
            versaoConhecida = bundle.versaoOpa();
        }
        List<PoliticaResumoDto> politicas = new ArrayList<>();
        for (Map.Entry<String, String> politica : preparacao.politicasCarregadas().entrySet()) {
            politicas.add(new PoliticaResumoDto(politica.getKey(), politica.getValue().lines().count()));
        }
        politicas.sort(Comparator.comparing(PoliticaResumoDto::id));
        JsonNode config = opa.exigir(Requisicao.get("/v1/config")).getJson().path("result");
        PublicacaoDto publicada = bundles.publicada();
        BundleResumoDto resumoBundle = new BundleResumoDto(
                bundle == null ? null : bundle.revisaoAtiva(),
                publicada == null ? null : publicada.revisao(),
                bundle == null ? null : bundle.ultimaAtivacao(),
                bundle == null ? List.of() : bundle.erros());
        OpaStatusDto opaStatus = new OpaStatusDto(versaoConhecida, saudavel, resumoBundle, politicas, config);
        return registro.resultado(new StatusDto(opaStatus, statusOpenFga(),
                new EmissorResumoDto(emissor.kidAtual(), emissor.quantidadeChaves(), emissor.issuer()), receptor.total()));
    }

    private OpenFgaResumoDto statusOpenFga() {
        try {
            String store = openfga.localizarStore(true);
            if (store == null) {
                return new OpenFgaResumoDto(true, null, null, 0);
            }
            String modelo;
            try {
                modelo = openfga.exigirModelo();
            } catch (RuntimeException e) {
                modelo = null;
            }
            return new OpenFgaResumoDto(true, store, modelo, preparacao.lerTuplas(store).size());
        } catch (DependenciaIndisponivelException e) {
            return new OpenFgaResumoDto(false, null, null, 0);
        }
    }

    public ResultadoDto<PreparacaoDto> preparar() {
        return registro.resultado(preparacao.preparar());
    }

    public ResultadoDto<PreparacaoDto> recriar() {
        return registro.resultado(preparacao.recriar());
    }

    /** Tudo o que se precisa para repetir os roteiros fora do lab. APENAS PARA ESTUDO. */
    public ResultadoDto<CredenciaisDto> credenciais() {
        List<EnderecoDto> enderecos = List.of(
                new EnderecoDto("Frontend do lab", "http://localhost:24500"),
                new EnderecoDto("API REST do OPA", Lab.OPA_HOST + "/v1/data"),
                new EnderecoDto("Saúde do OPA (com bundles)", Lab.OPA_HOST + "/health?bundles"),
                new EnderecoDto("API HTTP do OpenFGA", Lab.OPENFGA_HOST + "/stores"),
                new EnderecoDto("JWKS do mini-emissor", Lab.BACKEND_HOST + "/v1/emissor/jwks.json"),
                new EnderecoDto("Bundle publicado", Lab.BACKEND_HOST + "/v1/opa/bundles/lab.tar.gz"),
                new EnderecoDto("Swagger UI do backend", Lab.BACKEND_HOST + "/q/swagger-ui"));
        List<PersonaDto> personas = Lab.PERSONAS.stream()
                .map(p -> new PersonaDto(p.usuario(), p.papeis(), p.departamento(), p.descricao())).toList();
        String store = openfga.storeIdConhecido() == null ? "<id do store>" : openfga.storeIdConhecido();
        List<String> comandos = List.of(
                "curl -s " + Lab.OPA_HOST + "/v1/policies | jq '.result[].id'",
                "curl -s -X POST " + Lab.OPA_HOST + "/v1/data/lab/api/decisao -d '{\"input\":{\"metodo\":\"GET\",\"caminho\":[\"pedidos\",\"101\"],"
                        + "\"usuario\":{\"nome\":\"carla\",\"papeis\":[\"cliente\"]},\"hora\":10}}' | jq",
                "docker exec -it " + Lab.CONTAINER_OPA + " sh",
                CliUtils.opaDocker("-v \"$PWD/backend/src/main/resources/bundle:/b\"", "test -v /b"),
                CliUtils.fga("query", "check", "--store-id", store, "user:carla", "viewer", "document:catalogo"),
                "curl -sN " + Lab.BACKEND_HOST + "/v1/opa/eventos");
        return registro.resultado(new CredenciaisDto(enderecos, personas, comandos));
    }
}
