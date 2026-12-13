package at.laplace.tests;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolParser;

public class SymbolParserTest {
    
    private static List<SymbolLocation> parse(String code) throws IOException {
        var parser = new SymbolParser();
        try (var stream = new ByteArrayInputStream(code.getBytes(StandardCharsets.UTF_8))) {
            return parser.parse(stream);
        }
    }
    
    @Test
    public void blockInSameLine() throws IOException {
        var code = """
                label   .block
                        .bend
                """;
        var symbols = parse(code);
        Assertions.assertEquals(1, symbols.size());
        var symbol = symbols.get(0);
        Assertions.assertEquals("label", symbol.name());
        Assertions.assertEquals(SymbolKind.BLOCK, symbol.kind());
    }

    @Test
    public void labeInFrontBlock() throws IOException {
        var code = """
                label 
                        .block
                        .bend
                """;
        var symbols = parse(code);
        Assertions.assertEquals(1, symbols.size());
        var symbol = symbols.get(0);
        Assertions.assertEquals("label", symbol.name());
        Assertions.assertEquals(SymbolKind.BLOCK, symbol.kind());
    }

    @Test
    public void labeInFrontBlockWithComments() throws IOException {
        var code = """
                label
                ; comment
                        .block
                        .bend
                """;
        var symbols = parse(code);
        Assertions.assertEquals(1, symbols.size());
        var symbol = symbols.get(0);
        Assertions.assertEquals("label", symbol.name());
        Assertions.assertEquals(SymbolKind.BLOCK, symbol.kind());
    }

}
