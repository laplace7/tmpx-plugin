package at.laplace.tmpxplugin.scanner;

public class ReuseTokenFactory extends TokenFactory {

    private final Token token;
    
    public ReuseTokenFactory() {
        token = new Token();
    }
    
    protected Token set(TokenType type) {
        token.type = type;
        token.text = builder.toString();
        return token;
    }
    
}