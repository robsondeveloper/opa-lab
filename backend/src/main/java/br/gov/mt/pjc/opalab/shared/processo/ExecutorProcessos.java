package br.gov.mt.pjc.opalab.shared.processo;

import br.gov.mt.pjc.opalab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.opalab.shared.http.RegistroChamadas;
import br.gov.mt.pjc.opalab.shared.util.MascaraUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * Ponto único de instrumentação dos processos: executa o binário {@code opa} (eval, test, check, fmt,
 * build, sign) num diretório temporário, com timeout de 30 s, e registra uma {@link ChamadaDto} com alvo
 * {@code PROCESSO}: o comando, o diretório, o exit code, a saída e a CLI equivalente com {@code docker run}.
 */
@ApplicationScoped
public class ExecutorProcessos {

    private static final Logger LOG = Logger.getLogger(ExecutorProcessos.class);
    public static final String IDENTIDADE = "backend (uid 1001)";

    @ConfigProperty(name = "lab.opa.binario")
    String binario;

    @ConfigProperty(name = "lab.opa.timeout-processo", defaultValue = "30s")
    java.time.Duration timeout;

    @Inject
    RegistroChamadas registro;

    public boolean disponivel() {
        return Files.isExecutable(Path.of(binario));
    }

    public String binario() {
        return binario;
    }

    /** Diretório temporário novo (um por execução: nada vaza de uma para outra). */
    public Path novoDiretorio() {
        try {
            return Files.createTempDirectory("opa-lab-");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Grava os arquivos (caminho relativo → conteúdo) dentro de {@code base}. */
    public void gravar(Path base, Map<String, String> arquivos) {
        try {
            for (Map.Entry<String, String> arquivo : arquivos.entrySet()) {
                Path destino = base.resolve(arquivo.getKey()).normalize();
                if (!destino.startsWith(base)) {
                    throw new IllegalArgumentException("Caminho fora do diretório de trabalho: " + arquivo.getKey());
                }
                Files.createDirectories(destino.getParent());
                Files.writeString(destino, arquivo.getValue(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Executa {@code opa <argumentos>} em {@code diretorio}.
     *
     * @param cli          comando equivalente para o aluno repetir (docker run ...)
     * @param arquivos     descrição dos arquivos de entrada (vai no corpo da chamada)
     * @param saidasAceitas exit codes que fazem parte do fluxo normal (ex.: 2 = testes falharam)
     */
    public ResultadoProcesso executar(Path diretorio, List<String> argumentos, String cli, String arquivos, Set<Integer> saidasAceitas) {
        if (!disponivel()) {
            throw new ProcessoException(503, "O binário opa não foi encontrado em " + binario + ". No compose ele vem na "
                    + "imagem do backend; no quarkus:dev, instale o opa e ajuste lab.opa.binario (LAB_OPA_BINARIO).");
        }
        List<String> comando = new ArrayList<>();
        comando.add(binario);
        comando.addAll(argumentos);
        Path saida = diretorio.resolve(".saida.txt");
        Path erros = diretorio.resolve(".erros.txt");
        long inicio = System.nanoTime();
        try {
            Process processo = new ProcessBuilder(comando)
                    .directory(diretorio.toFile())
                    .redirectOutput(saida.toFile())
                    .redirectError(erros.toFile())
                    .start();
            if (!processo.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                processo.destroyForcibly();
                registrar(diretorio, argumentos, cli, arquivos, null, RegistroChamadas.duracaoMs(inicio), null,
                        "Timeout: o processo passou de " + timeout.toSeconds() + " s e foi encerrado");
                throw new ProcessoException(504, "O opa " + argumentos.getFirst() + " não terminou em " + timeout.toSeconds() + " s.");
            }
            ResultadoProcesso resultado = new ResultadoProcesso(processo.exitValue(), ler(saida), ler(erros), RegistroChamadas.duracaoMs(inicio));
            String erro = resultado.sucesso() || saidasAceitas.contains(resultado.codigoSaida()) ? null
                    : "exit code " + resultado.codigoSaida() + ": " + primeiraLinha(resultado.tudo());
            registrar(diretorio, argumentos, cli, arquivos, resultado.codigoSaida(), resultado.duracaoMs(), resultado.tudo(), erro);
            LOG.debugf("opa %s -> %d (%.1f ms)", String.join(" ", argumentos), resultado.codigoSaida(), resultado.duracaoMs());
            return resultado;
        } catch (IOException e) {
            throw new ProcessoException(503, "Não foi possível executar " + binario + ": " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProcessoException(504, "Execução interrompida");
        } finally {
            apagarSilencioso(saida);
            apagarSilencioso(erros);
        }
    }

    /** Apaga o diretório temporário inteiro. */
    public void apagar(Path diretorio) {
        if (diretorio == null) {
            return;
        }
        try (Stream<Path> caminhos = Files.walk(diretorio)) {
            caminhos.sorted(Comparator.reverseOrder()).forEach(ExecutorProcessos::apagarSilencioso);
        } catch (IOException e) {
            LOG.debugf("Não foi possível apagar %s: %s", diretorio, e.getMessage());
        }
    }

    private void registrar(Path diretorio, List<String> argumentos, String cli, String arquivos, Integer codigo,
                           double duracao, String saida, String erro) {
        if (!RegistroChamadas.ativo()) {
            return;
        }
        String corpo = "opa " + String.join(" ", argumentos) + (arquivos == null || arquivos.isBlank() ? "" : "\n\n" + arquivos);
        registro.registrar(new ChamadaDto(ChamadaDto.ALVO_PROCESSO, cli, "EXEC", diretorio.toString(), codigo, duracao,
                IDENTIDADE, List.of(), MascaraUtils.truncar(MascaraUtils.mascararJwtsNoTexto(corpo)),
                saida == null || saida.isBlank() ? null : MascaraUtils.truncar(MascaraUtils.mascararJwtsNoTexto(saida)), erro));
    }

    private static String ler(Path arquivo) throws IOException {
        return Files.exists(arquivo) ? Files.readString(arquivo, StandardCharsets.UTF_8) : "";
    }

    private static String primeiraLinha(String texto) {
        if (texto == null || texto.isBlank()) {
            return "(sem saída)";
        }
        String linha = texto.strip().lines().findFirst().orElse("");
        return linha.length() > 300 ? linha.substring(0, 300) + "…" : linha;
    }

    private static void apagarSilencioso(Path caminho) {
        try {
            Files.deleteIfExists(caminho);
        } catch (IOException e) {
            // diretório temporário: o sistema limpa depois
        }
    }
}
