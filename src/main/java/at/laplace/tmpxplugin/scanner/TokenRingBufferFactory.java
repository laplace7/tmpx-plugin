package at.laplace.tmpxplugin.scanner;

public class TokenRingBufferFactory extends TokenFactory {

    private final Token[] tokens;
    private int index;
    
    public TokenRingBufferFactory(int size) {
        tokens = new Token[size];
        for (int i = 0; i < size; i ++) {
            tokens[i] = new Token();
        }
    }
    
    @Override
    public void setBuilder(StringBuilder builder) {
        this.builder = builder;            
    }

    public void drop() {
        index --;
        if (index < 0) {
            index = tokens.length;
        }
    }
    
    protected Token set(TokenType type) {
        var current = tokens[index % tokens.length];
        index ++;
        current.type = type;
        current.text = builder.toString();
        return current;
    }
   
}