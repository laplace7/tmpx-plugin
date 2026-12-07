package at.laplace.tmpxplugin.scanner;

public class Token {
    public TokenType type;
    public String text;
    public int column;
    // 0 label
    // 1 instruction, directive, macro call
    // 2 parameters
    public LogicalColumn logicalColumn;
}