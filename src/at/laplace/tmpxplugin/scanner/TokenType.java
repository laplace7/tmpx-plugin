package at.laplace.tmpxplugin.scanner;

public enum TokenType {
    EOL,
    UNDEFINED,
    WHITESPACE,
    COMMENT,
    STRING,
    CONSTANT,
    OPERATOR,
    MACRO_CALL,
    MACRO_PARAMETER,
    DIRECTIVE,
    INSTRUCTION,
    OTHER,
    // tmpx symbol file
    LINE_NUMBER,
    ADDRESS,
    VALUE
}