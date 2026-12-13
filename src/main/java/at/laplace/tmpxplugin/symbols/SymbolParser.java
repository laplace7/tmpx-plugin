package at.laplace.tmpxplugin.symbols;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Status;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Directives;
import at.laplace.tmpxplugin.scanner.ITokenFactory;
import at.laplace.tmpxplugin.scanner.ReuseTokenFactory;
import at.laplace.tmpxplugin.scanner.StringScanner;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.scanner.Token;
import at.laplace.tmpxplugin.scanner.TokenType;

public class SymbolParser {

    private IFile file;

    List<SymbolLocation> pendingLabels;
    
    List<SymbolLocation> symbols;

    private int lineNumber;
    private int labelColumn;
    private StringScanner scanner; 
    private TmpScanner<Token> tokenizer;
    private Token token;
    private boolean globalScope;

    public List<SymbolLocation> parse(IFile file) {
        this.file = file;
        try {
            return parse(file.getContents(true));
        } catch (CoreException e) {
            Activator.getDefault().getLog().log(new Status(Status.ERROR,
                    Constants.PLUGIN_ID, Status.OK, "Error parsing file", e));
        }
        return List.of();
    }

    public List<SymbolLocation> parse(InputStream inputStream) {
        pendingLabels = new ArrayList<SymbolLocation>();
        symbols = new ArrayList<SymbolLocation>();

        scanner = new StringScanner();
        ITokenFactory<Token> tokenFactory = new ReuseTokenFactory();
        tokenizer = new TmpScanner<Token>(tokenFactory);
        // local scopes are between: .block ... .bend and .macro .endm
        globalScope = true;

        try (var inputStreamReader = new InputStreamReader(inputStream);
                var reader = new BufferedReader(inputStreamReader, 8192)) {
            String line = null;
            lineNumber = 0;
            for (lineNumber = 0; (line = reader
                    .readLine()) != null; lineNumber++) {

                if (line.isEmpty()) {
                    continue;
                }

                scanner.setLine(line);
                nextToken();

                scanLine();
            }

            addPendingLabels(SymbolKind.LABEL);

            symbols.sort(SymbolParser::byName);
        } catch (IOException e) {
            Activator.getDefault().getLog()
                    .log(new Status(Status.ERROR, Constants.PLUGIN_ID,
                            Status.OK, "I/O error parsing file", e));
        }

        return symbols;
    }
    
    private static int byName(SymbolLocation a, SymbolLocation b) {
        return a.name().compareTo(b.name());
    }

    private void nextToken() {
        token = tokenizer.evaluate(scanner);
    }
    
    private void skipWhiteToken() {
        if (token.type == TokenType.WHITESPACE) {
            nextToken();
        }
    }
    
    private void scanLine() {
        String label = null;
        labelColumn = tokenizer.getTokenColumn();
        if (token.type == TokenType.LABEL) {
            label = token.text;
            // consume the "label" token
            nextToken();
        }
        
        // Two cases:
        // 1) skip the white spaces after the label
        // 2) the line starts with white spaces, skip them
        skipWhiteToken();
        
        String directive = token.type == TokenType.DIRECTIVE ? token.text : null;

        // TMP on C64 does not allow in the same line
        // a label in front of the .block-directive; 
        // TMPx does allow it
        if (label == null && token.type == TokenType.DIRECTIVE && Directives.BLOCK.equals(token.text)) {
            addPendingLabels(SymbolKind.BLOCK);
        } else if (label == null && token.type == TokenType.COMMENT) {
            // postpone decision about label or block to next line
        } else {
            addPendingLabels(SymbolKind.LABEL);
        }
        
        if (globalScope && label != null) {
            addLabel(label);
        }
        
        if (beginLocalScope(directive)) {
            globalScope = false;
        } else if (endLocalScope(directive)) {
            globalScope = true;
        }
    }
    
    private SymbolLocation location(String name, SymbolKind kind, String data) {
        return new SymbolLocation(name, kind, file, lineNumber, labelColumn, data);
    }

    private SymbolLocation location(String name, SymbolKind kind) {
        return location(name, kind, null);
    }
    
    private void addAssignment(String label) {
        nextToken();
        skipWhiteToken();
        var builder = new StringBuilder();
        while (isPartOfValue(token)) {
            builder.append(token.text);
            nextToken();
        }
        var value = builder.toString().trim();
        symbols.add(location(label, SymbolKind.CONST, value.isEmpty() ? null : value));
    }
    
    private static boolean isPartOfValue(Token token) {
        return switch(token.type) {
        case COMMENT, EOS -> false;
        default -> true;
        };
    }
    
    private void addPendingLabels(SymbolKind kind) {
        for (var symbol : pendingLabels) {
            symbols.add(symbol.setKind(kind));
        }
        pendingLabels.clear();
    }
    
    private void addLabel(String label) {
        // label
        // label = value
        // label .macro or .segment
        if (token.type == TokenType.DIRECTIVE) {
            switch (token.text) {
            case Directives.BLOCK:
                symbols.add(location(label, SymbolKind.BLOCK));
                break;
            case Directives.MACRO, Directives.SEGMENT:
                // the label of a macro/segment must be on the same line
                symbols.add(location(label, SymbolKind.MACRO));
                break;
            case Directives.VAR:
                addAssignment(label);
                break;
            case Directives.INLCUDE:
                symbols.add(location(label, SymbolKind.LABEL));
                break;
            default:
                pendingLabels.add(location(label, null));
            }
        } else if (token.type == TokenType.OPERATOR && Directives.ASSIGNMENT.equals(token.text)) {
            addAssignment(label);
        } else {
            pendingLabels.add(location(label, null));
        }
    }
    
    private static boolean beginLocalScope(String directive) {
        return Directives.BLOCK.equals(directive) || Directives.MACRO.equals(directive);
    }
    
    private static boolean endLocalScope(String directive) {
        return Directives.BEND.equals(directive) || Directives.ENDM.equals(directive);
    }
}
