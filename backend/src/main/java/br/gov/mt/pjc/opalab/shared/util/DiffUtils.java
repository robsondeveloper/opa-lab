package br.gov.mt.pjc.opalab.shared.util;

import br.gov.mt.pjc.opalab.features.testes.dtos.LinhaDiffDto;

import java.util.ArrayList;
import java.util.List;

/** Diff de linhas (LCS) com contexto, no estilo do diff unificado. Suficiente para arquivos pequenos. */
public final class DiffUtils {

    private DiffUtils() {
    }

    public static List<LinhaDiffDto> diff(String antes, String depois, int contexto) {
        String[] a = antes.stripTrailing().split("\n", -1);
        String[] b = depois.stripTrailing().split("\n", -1);
        int[][] lcs = new int[a.length + 1][b.length + 1];
        for (int i = a.length - 1; i >= 0; i--) {
            for (int j = b.length - 1; j >= 0; j--) {
                lcs[i][j] = a[i].equals(b[j]) ? lcs[i + 1][j + 1] + 1 : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
            }
        }
        List<LinhaDiffDto> completo = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < a.length || j < b.length) {
            if (i < a.length && j < b.length && a[i].equals(b[j])) {
                completo.add(new LinhaDiffDto(" ", j + 1, b[j]));
                i++;
                j++;
            } else if (i < a.length && (j == b.length || lcs[i + 1][j] >= lcs[i][j + 1])) {
                completo.add(new LinhaDiffDto("-", i + 1, a[i]));
                i++;
            } else {
                completo.add(new LinhaDiffDto("+", j + 1, b[j]));
                j++;
            }
        }
        // mantém só as mudanças e `contexto` linhas ao redor
        boolean[] manter = new boolean[completo.size()];
        for (int k = 0; k < completo.size(); k++) {
            if (!" ".equals(completo.get(k).tipo())) {
                for (int m = Math.max(0, k - contexto); m <= Math.min(completo.size() - 1, k + contexto); m++) {
                    manter[m] = true;
                }
            }
        }
        List<LinhaDiffDto> resultado = new ArrayList<>();
        boolean omitiu = false;
        for (int k = 0; k < completo.size(); k++) {
            if (manter[k]) {
                resultado.add(completo.get(k));
                omitiu = false;
            } else if (!omitiu && !resultado.isEmpty()) {
                resultado.add(new LinhaDiffDto("…", null, ""));
                omitiu = true;
            }
        }
        if (!resultado.isEmpty() && "…".equals(resultado.getLast().tipo())) {
            resultado.removeLast();
        }
        return resultado;
    }
}
