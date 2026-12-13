package br.gov.mt.pjc.opalab.shared.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Lê e escreve {@code .tar.gz} no formato ustar, o suficiente para bundles do OPA (arquivos de texto
 * pequenos). Usado quando o bundle é empacotado sem o {@code opa build} (modos SEM_COMPILAR e ADULTERADO)
 * e para servir o espaço de trabalho ao aluno.
 */
public final class TarGzUtils {

    private static final int BLOCO = 512;

    private TarGzUtils() {
    }

    /** Empacota (caminho → conteúdo). Os caminhos são relativos à raiz do bundle ("lab/bundle/loja.rego"). */
    public static byte[] empacotar(Map<String, byte[]> arquivos) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
            for (Map.Entry<String, byte[]> arquivo : arquivos.entrySet()) {
                gzip.write(cabecalho(arquivo.getKey(), arquivo.getValue().length));
                gzip.write(arquivo.getValue());
                int resto = arquivo.getValue().length % BLOCO;
                if (resto != 0) {
                    gzip.write(new byte[BLOCO - resto]);
                }
            }
            gzip.write(new byte[BLOCO * 2]);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /** Desempacota um .tar.gz (só arquivos regulares; diretórios são ignorados). */
    public static Map<String, byte[]> desempacotar(byte[] tarGz) {
        Map<String, byte[]> arquivos = new LinkedHashMap<>();
        try (InputStream entrada = new GZIPInputStream(new ByteArrayInputStream(tarGz))) {
            byte[] tudo = entrada.readAllBytes();
            int posicao = 0;
            while (posicao + BLOCO <= tudo.length) {
                String nome = texto(tudo, posicao, 100);
                if (nome.isEmpty()) {
                    break;
                }
                String prefixo = texto(tudo, posicao + 345, 155);
                long tamanho = Long.parseLong(texto(tudo, posicao + 124, 12).trim().isEmpty() ? "0" : texto(tudo, posicao + 124, 12).trim(), 8);
                char tipo = (char) tudo[posicao + 156];
                posicao += BLOCO;
                if (tipo == '0' || tipo == 0) {
                    byte[] conteudo = new byte[(int) tamanho];
                    System.arraycopy(tudo, posicao, conteudo, 0, (int) tamanho);
                    String caminho = (prefixo.isEmpty() ? "" : prefixo + "/") + nome;
                    arquivos.put(caminho.startsWith("/") ? caminho.substring(1) : caminho, conteudo);
                }
                posicao += (int) ((tamanho + BLOCO - 1) / BLOCO) * BLOCO;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return arquivos;
    }

    private static byte[] cabecalho(String nome, long tamanho) {
        byte[] cabecalho = new byte[BLOCO];
        escrever(cabecalho, 0, 100, nome);
        escrever(cabecalho, 100, 8, "0000644");
        escrever(cabecalho, 108, 8, "0000000");
        escrever(cabecalho, 116, 8, "0000000");
        escrever(cabecalho, 124, 12, String.format("%011o", tamanho));
        escrever(cabecalho, 136, 12, String.format("%011o", System.currentTimeMillis() / 1000));
        for (int i = 148; i < 156; i++) {
            cabecalho[i] = ' ';
        }
        cabecalho[156] = '0';
        escrever(cabecalho, 257, 6, "ustar");
        escrever(cabecalho, 263, 2, "00");
        long soma = 0;
        for (byte b : cabecalho) {
            soma += b & 0xff;
        }
        escrever(cabecalho, 148, 8, String.format("%06o", soma) + "\0 ");
        return cabecalho;
    }

    private static void escrever(byte[] destino, int inicio, int tamanho, String valor) {
        byte[] bytes = valor.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > tamanho) {
            throw new IllegalArgumentException("Nome longo demais para o tar: " + valor);
        }
        System.arraycopy(bytes, 0, destino, inicio, bytes.length);
    }

    private static String texto(byte[] origem, int inicio, int tamanho) {
        int fim = inicio;
        while (fim < inicio + tamanho && origem[fim] != 0) {
            fim++;
        }
        return new String(origem, inicio, fim - inicio, StandardCharsets.UTF_8);
    }
}
