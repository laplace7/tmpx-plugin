package at.laplace.tmpxplugin.scanner;

public class Parser {
    
    protected static final boolean SKIP_WHITESPACE_TOKEN = true;
    protected static final boolean KEEP_WHITESPACE_TOKEN = false;
    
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
        init(line, SKIP_WHITESPACE_TOKEN);
    }
    
    protected void init(String line, boolean skipWhitespace) {
        scanner.setLine(line);
        la = evaluate(skipWhitespace);
        next(skipWhitespace); // read look ahead token
    }

    private Token evaluate(boolean skipWhitespace) {
        var token = tokenizer.evaluate(scanner);
        token.column = tokenizer.getTokenColumn();
        token.logicalColumn = tokenizer.getTokenLogicalColumn();
        
        if (!skipWhitespace || token.type != TokenType.WHITESPACE) {
            return token;
        }
        tokenRingBuffer.drop();
        
        token = tokenizer.evaluate(scanner);
        token.column = tokenizer.getTokenColumn();
        token.logicalColumn = tokenizer.getTokenLogicalColumn();
        return token;
    }

    protected void next() {
        next(SKIP_WHITESPACE_TOKEN);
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
