package br.gov.mt.pjc.opalab.features.opa.services;

import br.gov.mt.pjc.opalab.features.opa.dtos.DecisaoRecebidaDto;
import br.gov.mt.pjc.opalab.features.opa.dtos.ErroBundleDto;
import br.gov.mt.pjc.opalab.features.opa.dtos.EventoOpaDto;
import br.gov.mt.pjc.opalab.features.opa.dtos.StatusBundleDto;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.opalab.shared.util.MascaraUtils;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.operators.multi.processors.BroadcastProcessor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.GZIPInputStream;

/**
 * Recebe o que o OPA envia ao backend (decision logs em lote, status, pedidos de bundle), guarda os
 * últimos 500 decision logs em memória e repassa tudo ao navegador pelo SSE {@code /v1/opa/eventos}.
 */
@ApplicationScoped
public class ReceptorOpa {

    private static final Logger LOG = Logger.getLogger(ReceptorOpa.class);
    private static final int LIMITE = 500;
    public static final String IDENTIDADE = "OPA (" + Lab.CONTAINER_OPA + ")";
    private static final String CLI_SSE = "curl -sN " + Lab.BACKEND_HOST + "/v1/opa/eventos";

    @Inject
    JsonMapper json;

    private final Deque<DecisaoRecebidaDto> decisoes = new ConcurrentLinkedDeque<>();
    private final AtomicLong total = new AtomicLong();
    private final AtomicLong consultasBundle = new AtomicLong();
    private final BroadcastProcessor<EventoOpaDto> processador = BroadcastProcessor.create();
    private volatile StatusBundleDto ultimoStatus;

    /** Fluxo para o SSE: eventos reais + um "PING" a cada 20 s, que mantém a conexão viva. */
    public Multi<EventoOpaDto> fluxo() {
        Multi<EventoOpaDto> pings = Multi.createFrom().ticks().every(Duration.ofSeconds(20))
                .map(t -> new EventoOpaDto("PING", agora(), "conexão viva", null, null, null, null));
        return Multi.createBy().merging().streams(processador, pings);
    }

    public List<DecisaoRecebidaDto> decisoes() {
        return List.copyOf(decisoes);
    }

    public long total() {
        return total.get();
    }

    public long consultasBundle() {
        return consultasBundle.get();
    }

    public StatusBundleDto ultimoStatus() {
        return ultimoStatus;
    }

    public void limpar() {
        decisoes.clear();
        total.set(0);
    }

    /** POST /v1/opa/logs: array JSON, normalmente comprimido com gzip (Content-Encoding: gzip). */
    public int receberLogs(byte[] corpo) {
        long inicio = System.nanoTime();
        byte[] texto = descomprimir(corpo);
        JsonNode lote;
        try {
            lote = json.readTree(texto);
        } catch (JacksonException e) {
            LOG.warnf("Decision logs ilegíveis: %s", e.getOriginalMessage());
            return 0;
        }
        List<DecisaoRecebidaDto> novas = new ArrayList<>();
        for (JsonNode evento : lote.values()) {
            DecisaoRecebidaDto decisao = converter(evento);
            novas.add(decisao);
            decisoes.addFirst(decisao);
            total.incrementAndGet();
        }
        while (decisoes.size() > LIMITE) {
            decisoes.removeLast();
        }
        String resumo = novas.size() + (novas.size() == 1 ? " decisão recebida" : " decisões recebidas")
                + " (" + corpo.length + " bytes" + (corpo.length != texto.length ? " com gzip, " + texto.length + " sem" : "") + ")";
        ChamadaDto chamada = evento("POST /v1/opa/logs (" + novas.size() + (novas.size() == 1 ? " decisão)" : " decisões)"), 204,
                inicio, List.of("Content-Encoding: " + (corpo.length != texto.length ? "gzip" : "identity")),
                MascaraUtils.truncar(json.writeValueAsString(MascaraUtils.mascarar(lote))));
        emitir(new EventoOpaDto("DECISOES", agora(), resumo, novas, null, 204, chamada));
        return novas.size();
    }

    /** POST /v1/opa/status: o OPA avisa cada mudança (bundle baixado, ativado, com erro). */
    public void receberStatus(JsonNode corpo) {
        long inicio = System.nanoTime();
        StatusBundleDto status = converterStatus(corpo);
        ultimoStatus = status;
        String resumo = status.erros().isEmpty()
                ? "status: revisão ativa " + status.revisaoAtiva()
                : "status: erro no bundle (" + status.erros().getFirst().mensagem() + "); revisão ativa continua " + status.revisaoAtiva();
        ChamadaDto chamada = evento("POST /v1/opa/status", 200, inicio, List.of(), MascaraUtils.truncar(corpo.path("bundles").toString()));
        emitir(new EventoOpaDto("STATUS", agora(), resumo, null, status, 200, chamada));
    }

    /** GET /v1/opa/bundles/lab.tar.gz: registra a consulta (200 = baixou revisão nova, 304 = nada mudou). */
    public void registrarDownload(String seNenhumIgual, int statusHttp, String revisao, int tamanho) {
        long inicio = System.nanoTime();
        consultasBundle.incrementAndGet();
        List<String> cabecalhos = new ArrayList<>();
        if (seNenhumIgual != null) {
            cabecalhos.add("If-None-Match: " + seNenhumIgual);
        }
        cabecalhos.add("← ETag: \"" + revisao + "\"");
        String resumo = statusHttp == 304
                ? "o OPA consultou o bundle: nada mudou (304, revisão " + revisao + ")"
                : "o OPA baixou a revisão " + revisao + " (" + tamanho + " bytes)";
        ChamadaDto chamada = statusHttp == 304 ? null
                : evento("GET /v1/opa/bundles/lab.tar.gz", statusHttp, inicio, cabecalhos, null);
        emitir(new EventoOpaDto("BUNDLE", agora(), resumo, null, null, statusHttp, chamada));
    }

    public StatusBundleDto converterStatus(JsonNode corpo) {
        JsonNode bundle = corpo.path("bundles").path(Lab.BUNDLE);
        List<ErroBundleDto> erros = new ArrayList<>();
        if (bundle.has("code")) {
            erros.add(new ErroBundleDto(bundle.path("code").asString(), bundle.path("message").asString("")));
        }
        for (JsonNode erro : bundle.path("errors").values()) {
            erros.add(new ErroBundleDto(erro.path("code").asString(null), erro.path("message").asString(erro.toString())));
        }
        return new StatusBundleDto(
                bundle.path("active_revision").asString(null),
                bundle.path("last_request").asString(null),
                bundle.path("last_successful_download").asString(null),
                bundle.path("last_successful_activation").asString(null),
                erros,
                corpo.path("labels").path("version").asString(null));
    }

    private DecisaoRecebidaDto converter(JsonNode evento) {
        Map<String, String> revisoes = new LinkedHashMap<>();
        for (Map.Entry<String, JsonNode> bundle : evento.path("bundles").properties()) {
            revisoes.put(bundle.getKey(), bundle.getValue().path("revision").asString(""));
        }
        List<String> removidos = new ArrayList<>();
        evento.path("erased").values().forEach(item -> removidos.add(item.asString()));
        evento.path("masked").values().forEach(item -> removidos.add(item.asString() + " (mascarado)"));
        JsonNode input = evento.has("input") ? MascaraUtils.mascararSoJwts(evento.get("input")) : null;
        return new DecisaoRecebidaDto(
                evento.path("decision_id").asString(null),
                evento.path("timestamp").asString(null),
                evento.path("path").asString(evento.path("query").asString(null)),
                revisoes, input, evento.get("result"), removidos, evento.get("metrics"),
                evento.path("requested_by").asString(null));
    }

    private ChamadaDto evento(String caminho, Integer status, long inicio, List<String> cabecalhos, String corpo) {
        return new ChamadaDto(ChamadaDto.ALVO_EVENTO, CLI_SSE, "EVENTO", caminho, status,
                Math.round((System.nanoTime() - inicio) / 100_000.0) / 10.0, IDENTIDADE, cabecalhos, corpo, null, null);
    }

    private synchronized void emitir(EventoOpaDto evento) {
        processador.onNext(evento);
    }

    private static byte[] descomprimir(byte[] corpo) {
        if (corpo.length < 2 || (corpo[0] & 0xff) != 0x1f || (corpo[1] & 0xff) != 0x8b) {
            return corpo;
        }
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(corpo))) {
            return gzip.readAllBytes();
        } catch (IOException e) {
            LOG.warnf("Lote gzip inválido: %s", e.getMessage());
            return new byte[0];
        }
    }

    private static String agora() {
        return Instant.now().toString();
    }
}
