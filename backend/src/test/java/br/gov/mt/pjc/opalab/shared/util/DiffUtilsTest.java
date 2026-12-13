package br.gov.mt.pjc.opalab.shared.util;

import br.gov.mt.pjc.opalab.features.testes.dtos.LinhaDiffDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiffUtilsTest {

    @Test
    void deveMostrarAMudancaComContextoEOmitirOResto() {
        String antes = "a\nb\nc\nd\ne\nf\nx   :=  1\ng\n";
        String depois = "a\nb\nc\nd\ne\nf\nx := 1\ng\n";
        List<LinhaDiffDto> diff = DiffUtils.diff(antes, depois, 1);
        assertEquals(List.of(" ", "-", "+", " "), diff.stream().map(LinhaDiffDto::tipo).toList());
        assertEquals("x   :=  1", diff.get(1).texto());
        assertEquals("x := 1", diff.get(2).texto());
        assertEquals(7, diff.get(2).numero());
    }

    @Test
    void deveMarcarTrechoOmitidoEntreDuasMudancas() {
        List<LinhaDiffDto> diff = DiffUtils.diff("1\n2\n3\n4\n5\n6\n7", "1x\n2\n3\n4\n5\n6\n7x", 1);
        assertEquals(List.of("-", "+", " ", "…", " ", "-", "+"), diff.stream().map(LinhaDiffDto::tipo).toList());
    }

    @Test
    void naoDeveTerDiffParaTextosIguais() {
        assertEquals(List.of(), DiffUtils.diff("a\nb\n", "a\nb", 2));
    }
}
