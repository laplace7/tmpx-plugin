package at.laplace.tmpxplugin.scanner;

public enum TokenType {
    EOS,
    EOL,
    UNDEFINED,
    /* A token with one or more white spaces */
    WHITESPACE,
    COMMENT,
    STRING,
    CONSTANT,
    OPERATOR,
    MACRO_CALL,
    MACRO_PARAMETER,
    DIRECTIVE,
    INSTRUCTION,
    LABEL,
    // tmpx symbol file
    LINE_NUMBER,
    ADDRESS,
    VALUE,
    // template: ${name}
    TEMPLATE_VARIABLE
}