package at.laplace.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Supplier;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import at.laplace.tmpxplugin.scanner.ReuseTokenFactory;
import at.laplace.tmpxplugin.scanner.StringScanner;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.scanner.Token;
import at.laplace.tmpxplugin.scanner.TokenType;

public class ScannerTest {
    
    private static Supplier<Token> createTokenizer(String text) {
        var factory = new ReuseTokenFactory();
        final var scanner = new StringScanner();
        scanner.setLine(text);
        final var tokenizer = new TmpScanner<Token>(factory); 
        return () -> {
            var t = tokenizer.evaluate(scanner);
            if (t.type == TokenType.WHITESPACE) {
                // skip white space(s)
                t = tokenizer.evaluate(scanner);
            }
            return t;
        };
    }
    
    @Test
    public void testConst() {
        var tokenizer = createTokenizer("abc = xyz");
        var t = tokenizer.get();
        assertEquals(TokenType.LABEL, t.type);
        assertEquals("abc", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.OPERATOR, t.type);
        assertEquals("=", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.LABEL, t.type);
        assertEquals("xyz", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.EOS, t.type);
    }
    
    @Test
    public void testVar() {
        var tokenizer = createTokenizer("abc .var xyz+42");
        var t = tokenizer.get();
        assertEquals(TokenType.LABEL, t.type);
        assertEquals("abc", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.DIRECTIVE, t.type);
        assertEquals(".var", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.LABEL, t.type);
        assertEquals("xyz", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.OPERATOR, t.type);
        assertEquals("+", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.CONSTANT, t.type);
        assertEquals("42", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.EOS, t.type);
    }
    
    @Test
    public void testInstruction() {
        var tokenizer = createTokenizer("	sbc #1");
        var t = tokenizer.get();
        assertEquals(TokenType.INSTRUCTION, t.type);
        assertEquals("sbc", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.OPERATOR, t.type);
        assertEquals("#", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.CONSTANT, t.type);
        assertEquals("1", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.EOS, t.type);
    }
    
    @Test
    public void testString() {
        var tokenizer = createTokenizer(" \"abc\"\n");
        var t = tokenizer.get();
        assertEquals(TokenType.STRING, t.type);
        assertEquals("\"abc\"", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.EOS, t.type);
    }
    
    @Test
    public void testTemplateVariable() {
        var tokenizer = createTokenizer("${variable} .block\n");
        var t = tokenizer.get();
        assertEquals(TokenType.TEMPLATE_VARIABLE, t.type);
        assertEquals("${variable}", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.DIRECTIVE, t.type);
        assertEquals(".block", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.EOS, t.type);
    }
    
    @Disabled("tmpx does not support petscii: {\"}")
    @Test
    public void testStringIncludingPetscii() {
        var tokenizer = createTokenizer(" \"a{\"}b\"");
        var t = tokenizer.get();
        assertEquals(TokenType.STRING, t.type);
        assertEquals("\"a{\"}b\"", t.text);
        t = tokenizer.get();
        assertEquals(TokenType.EOS, t.type);
    }
    
}
