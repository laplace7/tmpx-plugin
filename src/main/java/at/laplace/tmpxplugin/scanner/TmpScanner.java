package at.laplace.tmpxplugin.scanner;

import org.eclipse.jface.text.rules.ICharacterScanner;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.ui.editor.ASMInstructionSet;

public class TmpScanner<T> {

    // symbol file prefix in front of code part
    // variations:
    // 1. lineNumber                           code?
    // 2. lineNumber hex4? hex2? hex2? hex2?   code?
    // 3.            hex4? hex2? hex2? hex2?   code?
    // lineNumber (columns: 1-4) ... decimal number 
    // hex4 (columns: 5-9) ... four hex digits
    // hex2 (columns: 11-12) ... two hex digits
    // hex2 (columns: 14-15) ... two hex digits
    // hex2 (columns: 17-18) ... two hex digits
    // hex2 (columns: 20-21) ... two hex digits
    // code (start column: ) ... source line

    private static int LINE_NUMBER_END_COLUMN = 4; // end columns are inclusive!
    private static int ADDRESS_END_COLUMN = 9;
    // private static int VALUE1_END_COLUMN = 12;
    // private static int VALUE2_END_COLUMN = 15;
    // private static int VALUE3_END_COLUMN = 18;
    private static int VALUE4_END_COLUMN = 21;
    private static int CODE_START_COLUMN = 24;
    
    
    private final ITokenFactory<T> factory;
    private final StringBuilder builder;
    private boolean verbose;
    private int startColumn;    
    // Two Issue: 
    // - dot is the or-operator, or can be the start of a directive (.if).
    // - hash (#) can start a macro expansion (#macro), or are can be the prefix of an argument (lda #10)
    private LogicalColumn logicalColumn;
    private LogicalColumn tokenLogicalColumn;
    private ICharacterScanner scanner;
    
    public TmpScanner(ITokenFactory<T> factory) {
        this.factory = factory;
        builder = new StringBuilder();
        factory.setBuilder(builder);
    }
    
    public void setVerbose(boolean verbose) {
        this.verbose = verbose;
    }
    
    private int read() {
        return scanner.read();
    }
    
    public int getTokenColumn() {
        return startColumn;
    }
    
    public LogicalColumn getTokenLogicalColumn() {
        return tokenLogicalColumn;
    }
    
    private T token(T token) {
        if (verbose) {
            Activator.getConsole().println("[%d] Token: '%s'".formatted(startColumn,  builder.toString()));
        }
        return token;
    }
    
    private void init(ICharacterScanner scanner) {
        this.scanner = scanner;
        reset();
        startColumn = scanner.getColumn();
        if (startColumn == 0) {
            logicalColumn = LogicalColumn.LABEL;
        }
        tokenLogicalColumn = logicalColumn;
        
    }
    
    public T evaluate(ICharacterScanner scanner) {
        init(scanner);
        startColumn = scanner.getColumn();
        if (startColumn == 0) {
            logicalColumn = LogicalColumn.LABEL;
        }
        tokenLogicalColumn = logicalColumn;
        if (verbose) {
            Activator.getConsole().println("[%d] evaluate".formatted(startColumn));
        }
        int c = read();
        if (c == -1) {
            return token(factory.eos());
        }
        append(c);
        return scanCode(c);
    }
    
    private T scanCode(int c) {
        if (Character.isWhitespace(c)) {
            return scanWhitespaces(c);
        }
        
        if (c == ';') {
            return scanComment();
        }
        
        if (logicalColumn != LogicalColumn.PARAMETERS) {
            // first try to detect macro-call, instructions and directives
            if (c == '#') {
                return scanMacroCall();
            }
            
            if (isWordStart(c) || c == '.') {
                return scanWord();
            }
            
            if (c == '$') {
                c = read();
                if (c == '{') {
                    append(c);
                    return scanTemplateVariable();
                } else {
                    scanner.unread();
                    c = '$';
                }
            }
            
            logicalColumn = LogicalColumn.PARAMETERS;
            tokenLogicalColumn = LogicalColumn.PARAMETERS;
        }
        
        if (c == '"') {
            return scanString();
        }
        
        if (c == '$') {
            return scanHexNumber();
        }
        
        if (c == '%') {
            return scanBinaryNumber();
        }
        
        if (c == '\\') {
            return scanMacroParameter();
        }
        
        if (isDigit(c)) {
            return scanNumber();
        }
        
        if (isOperator(c)) {
            return scanOperator();
        }
        
        if (isWordStart(c) || c == '.') {
            return scanWord();
        }
                    
        return token(factory.undefined());
    }
        
    public T scanSymbolFile(ICharacterScanner scanner) {
        init(scanner);
        if (verbose) {
            Activator.getConsole().println("[%d] evaluate".formatted(startColumn));
        }
        int c = read();
        if (c == -1) {
            return token(factory.eos());
        }
        if (startColumn < LINE_NUMBER_END_COLUMN) {
            return scanSymbol(c, TokenType.LINE_NUMBER, 4);
        }
        if (startColumn < ADDRESS_END_COLUMN) {
            return scanSymbol(c, TokenType.ADDRESS, 5);
        }
        if (startColumn < VALUE4_END_COLUMN) {
            return scanSymbol(c, TokenType.VALUE, 3);
        }
        for (int i = startColumn + 1; i < CODE_START_COLUMN; i ++) {
            startColumn = scanner.getColumn();
            c = read();
            if (c == -1) {
                 return token(factory.eos());
            }
        }        
        append(c);
        return scanCode(c);
    }
    
    private void reset() {
        builder.setLength(0);
    }
    
    private void append(int c) {
        builder.append((char) c);
    }
    
    T scanSymbol(int c, TokenType type, int length) {
        int i = 1;
        while(true) {
            if (c != ' ') {
                append(c);
            }
            if (i == length) {
                break;
            }
            i ++;
            c = read();
            if (c == -1) {
                return token(factory.eos());
            }
        }
        
        T token;
        if (type == TokenType.LINE_NUMBER) {
            token = factory.lineNumber();
        } else if (type == TokenType.ADDRESS) {
            token = factory.address();
        } else {
            token = factory.value();
        }
        return token(token);
    }
    
    T scanWhitespaces(int start) {
        // stop at line break
        // we skip over \r though!
        if (start == '\n') {
            return token(factory.whitespace());
        }
        int c = read();
        while (Character.isWhitespace(c)) {
            append(c);
            if (c == '\n') {
                return token(factory.whitespace());
            }
            c = read();
        }
        scanner.unread();
        return token(factory.whitespace());
    }
    
    T scanComment() {
        while (true) {
            int c = read();
            if (c == '\r' || c == '\n' || c == ICharacterScanner.EOF) {
                scanner.unread();
                break;
            }
            append(c);
        }
        return token(factory.comment());
    }
    
    T scanString() {
        // tmpx does not support {"}
        // code uncommented that scans petscii codes between "{" and "}"
        // boolean scanPetscii = false;
        while (true) {
            // tmpx does not have escape sequences that need special handling:
            // Examples: {pound}, {127}, {$20}
            int c = read();
            if (c == '\r' || c == '\n' || c == ICharacterScanner.EOF) {
                // unterminated string!
                scanner.unread();
                break;
            }
            append(c);
            // if (!scanPetscii && c == '{') {
            //     scanPetscii = true;
            //     continue;
            // }
            // if (scanPetscii && c != '}') {
            //     continue;
            // }
            if (c == '\"') {
                // terminated string
                break;
            }
        }
        return token(factory.string());
    }
    
    T scanHexNumber() {
        int c = read();
        while (isHexDigit(c)) {
            append(c);
            c = read();
        }
        scanner.unread();
        return token(factory.constant());
    }
    
    T scanBinaryNumber() {
        int c = read();
        while (isBinaryDigit(c)) {
            append(c);
            c = read();
        }
        scanner.unread();
        return token(factory.constant());
    }
    
    T scanMacroParameter() {
        int c = read();
        while (isDigit(c)) {
            append(c);
            c = read();
        }
        scanner.unread();
        return token(factory.macroParameter());
    }
    
    T scanNumber() {
        int c = read();
        while (isDigit(c)) {
            append(c);
            c = read();
        }
        scanner.unread();
        return token(factory.constant());
    }
    
    T scanOperator() {
        return token(factory.operator());
    }
    
    T scanMacroCall() {
        logicalColumn = LogicalColumn.PARAMETERS;
        tokenLogicalColumn = LogicalColumn.COMMAND;
        int c = read();
        while (isWordPart(c)) {
            append(c);
            c = read();
        }
        scanner.unread();
        return token(factory.macroCall());
    }
    
    T scanWord() {
        int c = read();
        while (isWordPart(c)) {
            append(c);
            c = read();
        }
        scanner.unread();
        
        var word = builder.toString();
        if (isInstruction(word) || isDirective(word)) {
            logicalColumn = LogicalColumn.PARAMETERS;
            tokenLogicalColumn = LogicalColumn.COMMAND;
        } else if (logicalColumn == LogicalColumn.LABEL) {
            // first label detected
            // next 'command' is expected
            logicalColumn = LogicalColumn.COMMAND;
        } else if (logicalColumn == LogicalColumn.COMMAND) {
            // second label detected
            // next parameters are expected
            logicalColumn = LogicalColumn.PARAMETERS;
            tokenLogicalColumn = LogicalColumn.COMMAND;
        }
        return token(getTokenForWord(word));
    }
    
    T scanTemplateVariable() {
        int c = read();
        while (c != '}' && isWordPart(c)) {
            append(c);
            c = read();
        }
        if (c == '}') {
            append(c);
        } else {
            scanner.unread();
        }
        return factory.templateVariable();
    }
        
    public static boolean isDigit(int c) {
        return '0' <= c && c <= '9';
    }
    
    public static boolean isBinaryDigit(int c) {
        return '0' == c || '1' == c;
    }
    
    public static boolean isHexDigit(int c) {
        if (isDigit(c)) {
            return true;
        }
        return 'a' <= c && c <= 'f' || 'A' <= c && c <= 'F';
    }
    
    public static boolean isOperator(int c) {
        return switch (c) {
        case '#','<','>','+','-','*','/','&','.',',',':','(',')','=','!','{','}' -> true;
        default -> false;
        };
    }
    
    public static boolean isWordStart(int c) {
        return c == '_' || 'a' <= c && c <= 'z' || 'A' <= c && c <= 'Z';
    }
    
    public static boolean isWordPart(int c) {
        return isWordStart(c) || isDigit(c) || c == '@';
    }
    
    T getTokenForWord(String word) {
        if (isInstruction(word)) {
            var i = ASMInstructionSet.getInstruction(word);
            var kind = i != null ? i.kind() : null;
            return factory.instruction(kind);
        }
        if (isDirective(word)) {
            var i = ASMInstructionSet.getDirective(word);
            var kind = i != null ? i.kind() : null;
            return factory.directive(kind);
        }
        // unknown or incomplete instruction or directive?
        if (tokenLogicalColumn == LogicalColumn.LABEL && word.startsWith(".")) {
            return factory.directive(null);
        }
        if (tokenLogicalColumn == LogicalColumn.COMMAND) {
            if (word.startsWith(".")) {
                return factory.directive(null);
            }
            return factory.instruction(null);
        }
        return factory.label();
    }
    
    private boolean isInstruction(String word) {
        if (word.indexOf('@') != -1) {
            // Treat word containing macro argument as instruction
            // Example from documentation: b@1
            return true;
        }
        return ASMInstructionSet.getInstructions().containsKey(word);
    }
    
    private boolean isDirective(String word) {
        return ASMInstructionSet.getDirectives().containsKey(word);
    }
}
