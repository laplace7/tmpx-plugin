package at.laplace.tmpxplugin.scanner;

public abstract class TokenFactory implements ITokenFactory<Token> {

    protected StringBuilder builder;
    
    public TokenFactory() {
    }
    
    @Override
    public void setBuilder(StringBuilder builder) {
        this.builder = builder;            
    }

    protected abstract Token set(TokenType type);
    
    @Override
    public Token eos() {
        return set(TokenType.EOS);
    }

    @Override
    public Token undefined() {
        return set(TokenType.UNDEFINED);
    }

    @Override
    public Token whitespace() {
        return set(TokenType.WHITESPACE);
    }

    @Override
    public Token comment() {
        return set(TokenType.COMMENT);
    }

    @Override
    public Token string() {
        return set(TokenType.STRING);
    }

    @Override
    public Token constant() {
        return set(TokenType.CONSTANT);
    }

    @Override
    public Token operator() {
        return set(TokenType.OPERATOR);
    }

    @Override
    public Token macroCall() {
        return set(TokenType.MACRO_CALL);
    }
    
    @Override
    public Token macroParameter() {
        return set(TokenType.MACRO_PARAMETER);
    }

    @Override
    public Token directive(String kind) {
        return set(TokenType.DIRECTIVE);
    }

    @Override
    public Token instruction(String kind) {
        return set(TokenType.INSTRUCTION);
    }

    @Override
    public Token label() {
        return set(TokenType.LABEL);
    }
    
    @Override
    public Token lineNumber() {
        return set(TokenType.LINE_NUMBER);
    }
    
    @Override
    public Token address() {
        return set(TokenType.ADDRESS);
    }
    
    @Override
    public Token value() {
        return set(TokenType.VALUE);
    }
    
    @Override
    public Token templateVariable() {
        return set(TokenType.TEMPLATE_VARIABLE);
    }
    
}