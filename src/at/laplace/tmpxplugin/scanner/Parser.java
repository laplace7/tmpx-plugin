package at.laplace.tmpxplugin.scanner;

public class Parser {
    
    final StringScanner scanner;
    final TokenRingBufferFactory tokenRingBuffer;
    final TmpScanner<Token> tokenizer;
    
    // current token
    protected Token t;
    // look ahead token
    protected Token la;

    public Parser() {
        scanner = new StringScanner();
        tokenRingBuffer = new TokenRingBufferFactory(2);
        tokenizer = new TmpScanner<Token>(tokenRingBuffer);
    }
    
    protected void init(String line) {
        scanner.setLine(line);
        la = evaluate(true);
        next(); // read look ahead token
    }

    private Token evaluate(boolean skipWhitespace) {
        var token = tokenizer.evaluate(scanner);
        token.column = tokenizer.getTokenColumn();
        
        if (!skipWhitespace || token.type != TokenType.WHITESPACE) {
            return token;
        }
        tokenRingBuffer.drop();
        
        token = tokenizer.evaluate(scanner);
        token.column = tokenizer.getTokenColumn();
        return token;
    }

    protected void next() {
        next(true);
    }
    
    protected void next(boolean skipWhitespace) {
        t = la;
        if (t.type != TokenType.EOS) {
            la = evaluate(skipWhitespace);
        } else {
            la = null;
        }
    }

}
