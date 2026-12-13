package br.gov.mt.pjc.opalab.features.bundles.services;

import br.gov.mt.pjc.opalab.features.bundles.dtos.ArquivoBundleDto;
import br.gov.mt.pjc.opalab.features.bundles.dtos.PublicacaoDto;
import br.gov.mt.pjc.opalab.features.bundles.enums.ModoPublicacaoEnum;
import br.gov.mt.pjc.opalab.shared.constants.Lab;
import br.gov.mt.pjc.opalab.shared.processo.ExecutorProcessos;
import br.gov.mt.pjc.opalab.shared.processo.ProcessoException;
import br.gov.mt.pjc.opalab.shared.processo.ResultadoProcesso;
import br.gov.mt.pjc.opalab.shared.util.CliUtils;
import br.gov.mt.pjc.opalab.shared.util.RecursosUtils;
import br.gov.mt.pjc.opalab.shared.util.TarGzUtils;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/**
 * Servidor de bundles: guarda o espaço de trabalho (arquivos editáveis do bundle), monta e assina
 * revisões com o binário {@code opa} e mantém a revisão publicada, que o OPA baixa em
 * {@code GET /v1/opa/bundles/lab.tar.gz}.
 *
 * <p>Raízes do bundle: {@code lab/bundle} e {@code system/log}. O que o bundle declara como raiz o OPA não
 * deixa gravar pela API REST (por isso as políticas dos módulos ficam fora: {@code lab.rego}, {@code lab.api}…).
 */
@ApplicationScoped
public class BundleService {

    /** Arquivos originais do bundle (src/main/resources/bundle/...). */
    public static final List<String> ARQUIVOS = List.of(
            "lab/bundle/loja.rego", "lab/bundle/loja_test.rego", "lab/bundle/data.json", "system/log/mask.rego",
            "system/log/mask_test.rego");
    private static final String CHAVE = "chaves/bundle-privada.pem";
    private static final String DIR_BUNDLE = "bundle";
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HHmmss");

    @Inject
    ExecutorProcessos executor;

    @Inject
    JsonMapper json;

    private final Map<String, String> originais = new LinkedHashMap<>();
    private final Map<String, String> espaco = new LinkedHashMap<>();
    private final List<PublicacaoDto> historico = new CopyOnWriteArrayList<>();
    private String chavePrivada;
    private volatile byte[] bytesPublicados;
    private volatile PublicacaoDto publicada;
    private int sequencia;

    @PostConstruct
    void carregar() {
        for (String caminho : ARQUIVOS) {
            originais.put(caminho, RecursosUtils.texto("bundle/" + caminho));
        }
        espaco.putAll(originais);
        chavePrivada = RecursosUtils.texto(CHAVE);
    }

    // ---------------------------------------------------------------- espaço de trabalho

    public synchronized List<ArquivoBundleDto> arquivos() {
        List<ArquivoBundleDto> lista = new ArrayList<>();
        espaco.forEach((caminho, conteudo) -> lista.add(new ArquivoBundleDto(caminho, conteudo,
                !conteudo.equals(originais.get(caminho)))));
        return lista;
    }

    public synchronized Map<String, String> espaco() {
        return new LinkedHashMap<>(espaco);
    }

    public synchronized ArquivoBundleDto salvar(String caminho, String conteudo) {
        espaco.put(caminho, conteudo);
        return new ArquivoBundleDto(caminho, conteudo, !conteudo.equals(originais.get(caminho)));
    }

    public synchronized void restaurar() {
        espaco.clear();
        espaco.putAll(originais);
    }

    /** O espaço de trabalho como .tar.gz sem assinatura (para o aluno repetir os comandos na CLI). */
    public synchronized byte[] espacoTarGz() {
        Map<String, byte[]> arquivos = new LinkedHashMap<>();
        arquivos.put(".manifest", manifesto("espaco-de-trabalho").toString().getBytes(StandardCharsets.UTF_8));
        espaco.forEach((caminho, conteudo) -> arquivos.put(caminho, conteudo.getBytes(StandardCharsets.UTF_8)));
        return TarGzUtils.empacotar(arquivos);
    }

    /** Grava o espaço de trabalho em {@code <base>/bundle} (para opa test, check e fmt). */
    public Path gravarEspaco(Path base) {
        Map<String, String> arquivos = new LinkedHashMap<>();
        espaco().forEach((caminho, conteudo) -> arquivos.put(DIR_BUNDLE + "/" + caminho, conteudo));
        executor.gravar(base, arquivos);
        return base.resolve(DIR_BUNDLE);
    }

    /** "# arquivos: lab/bundle/loja.rego (32 linhas), ..." para o corpo da chamada PROCESSO. */
    public String descreverEspaco() {
        List<String> partes = new ArrayList<>();
        espaco().forEach((caminho, conteudo) -> partes.add(caminho + " (" + conteudo.lines().count() + " linhas)"));
        return "# arquivos: " + String.join(", ", partes);
    }

    // ---------------------------------------------------------------- publicação

    public PublicacaoDto publicada() {
        return publicada;
    }

    public byte[] bytesPublicados() {
        return bytesPublicados;
    }

    public List<PublicacaoDto> historico() {
        List<PublicacaoDto> lista = new ArrayList<>(historico);
        java.util.Collections.reverse(lista);
        return lista;
    }

    public JsonNode manifestoPublicado() {
        return manifesto(publicada == null ? null : publicada.revisao());
    }

    /** Monta, assina e publica uma revisão nova do espaço de trabalho. */
    public synchronized PublicacaoDto publicar(ModoPublicacaoEnum modo) {
        String revisao = "r" + (sequencia + 1) + "-" + LocalTime.now().format(HORA);
        Path dir = executor.novoDiretorio();
        try {
            Path bundle = gravarEspaco(dir);
            Files.writeString(bundle.resolve(".manifest"), manifesto(revisao).toString());
            Files.writeString(dir.resolve("chave.pem"), chavePrivada);
            byte[] bytes = switch (modo) {
                case NORMAL -> construir(dir, revisao);
                case SEM_COMPILAR -> assinarSemCompilar(dir, bundle, revisao);
                case ADULTERADO -> adulterar(construir(dir, revisao));
            };
            List<String> nomes = new ArrayList<>(TarGzUtils.desempacotar(bytes).keySet());
            String mensagem = switch (modo) {
                case NORMAL -> "Publicado: o OPA busca a revisão nova em até 20 s (polling de 10 a 20 s).";
                case SEM_COMPILAR -> "Publicado sem compilar: se houver erro de Rego, o OPA recusa e mantém a revisão anterior.";
                case ADULTERADO -> "Publicado com lab/bundle/loja.rego alterado depois da assinatura: o OPA deve recusar.";
            };
            PublicacaoDto publicacao = new PublicacaoDto(revisao, modo.name(), Instant.now().toString(), bytes.length, true, nomes, mensagem);
            sequencia++;
            bytesPublicados = bytes;
            publicada = publicacao;
            historico.add(publicacao);
            while (historico.size() > 20) {
                historico.removeFirst();
            }
            return publicacao;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            executor.apagar(dir);
        }
    }

    /** opa build -b bundle --signing-key chave.pem --revision r -o lab.tar.gz (compila: erro de Rego → 400). */
    private byte[] construir(Path dir, String revisao) throws IOException {
        List<String> argumentos = List.of("build", "-b", DIR_BUNDLE, "--signing-key", "chave.pem", "--revision", revisao, "-o", "lab.tar.gz");
        String cli = CliUtils.baixarEspaco() + " && " + CliUtils.opaDocker(
                "-v \"$PWD:/w\" -w /w", "build -b bundle --signing-key backend/src/main/resources/" + CHAVE
                        + " --revision " + revisao + " -o lab.tar.gz");
        ResultadoProcesso resultado = executor.executar(dir, argumentos, cli, descreverEspaco(), Set.of());
        if (!resultado.sucesso()) {
            throw new ProcessoException(400, "O opa build recusou o bundle (nada foi publicado): " + resultado.tudo().strip());
        }
        return Files.readAllBytes(dir.resolve("lab.tar.gz"));
    }

    /** opa sign gera o .signatures.json sem compilar nada; o backend empacota o diretório. */
    private byte[] assinarSemCompilar(Path dir, Path bundle, String revisao) throws IOException {
        List<String> argumentos = List.of("sign", "--signing-key", "chave.pem", "--bundle", DIR_BUNDLE, "-o", DIR_BUNDLE);
        String cli = CliUtils.baixarEspaco() + " && " + CliUtils.opaDocker("-v \"$PWD:/w\" -w /w",
                "sign --signing-key backend/src/main/resources/" + CHAVE + " --bundle bundle -o bundle")
                + " && tar czf lab.tar.gz -C bundle .";
        ResultadoProcesso resultado = executor.executar(dir, argumentos, cli, descreverEspaco(), Set.of());
        if (!resultado.sucesso()) {
            throw new ProcessoException(400, "O opa sign falhou: " + resultado.tudo().strip());
        }
        Map<String, byte[]> arquivos = new LinkedHashMap<>();
        try (Stream<Path> caminhos = Files.walk(bundle)) {
            for (Path caminho : caminhos.filter(Files::isRegularFile).sorted().toList()) {
                arquivos.put("/" + bundle.relativize(caminho).toString().replace('\\', '/'), Files.readAllBytes(caminho));
            }
        }
        return TarGzUtils.empacotar(arquivos);
    }

    /** Troca o conteúdo de loja.rego DEPOIS da assinatura: o hash no .signatures.json deixa de bater. */
    private byte[] adulterar(byte[] assinado) {
        Map<String, byte[]> arquivos = TarGzUtils.desempacotar(assinado);
        String chave = arquivos.keySet().stream().filter(nome -> nome.endsWith("lab/bundle/loja.rego")).findFirst()
                .orElseThrow(() -> new IllegalStateException("loja.rego não está no bundle"));
        String alterado = new String(arquivos.get(chave), StandardCharsets.UTF_8)
                + "\n# alterado depois da assinatura: frete grátis para todos\nfrete_gratis := true if input.adulterado\n";
        arquivos.put(chave, alterado.getBytes(StandardCharsets.UTF_8));
        return TarGzUtils.empacotar(arquivos);
    }

    private JsonNode manifesto(String revisao) {
        ObjectNode manifesto = json.createObjectNode();
        if (revisao != null) {
            manifesto.put("revision", revisao);
        }
        manifesto.set("roots", json.valueToTree(Lab.RAIZES_BUNDLE));
        return manifesto;
    }
}
