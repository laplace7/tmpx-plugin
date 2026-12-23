package at.laplace.tmpxplugin.symbols;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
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

public class DebugSymbols {
    public ScanScope read(IFile input, IProgressMonitor monitor) {
        var scanner = new StringScanner();
        ITokenFactory<Token> tokenFactory = new ReuseTokenFactory();
        var tokenizer = new TmpScanner<Token>(tokenFactory);
        Supplier<Token> nextToken = () -> tokenizer.scanSymbolFile(scanner);
        var scope = new ScanScope();

        try (var inputStreamReader = new InputStreamReader(
                input.getContents(true));
                var reader = new BufferedReader(inputStreamReader, 8192)) {
            String line;
            while ((line = reader.readLine()) != null) {

                if (monitor.isCanceled())
                    throw new OperationCanceledException();

                if (line.isEmpty()) {
                    continue;
                }

                scanner.setLine(line);
                scanLine(scope, nextToken);
            }
            return scope;
        } catch (CoreException e) {
            Activator.getDefault().getLog().log(new Status(Status.INFO,
                    Constants.PLUGIN_ID, "Error" + e.getMessage()));
            return null;
        } catch (IOException e) {
            Activator.getDefault().getLog().log(new Status(Status.INFO,
                    Constants.PLUGIN_ID, "Error" + e.getMessage()));
            return null;
        }
    }
    
    public record Label(String name, String value) {
        public boolean valueIsAddress() {
            return value.chars().allMatch(d -> TmpScanner.isHexDigit(d));
        }
    }

    public static class ScanScope {
        // local scopes are between: .block ... .bend and .macro ... .endm
        private boolean global = true;
        public List<String> pendingLabels = new ArrayList<String>();
        public List<Label> labels = new ArrayList<Label>();
        public List<Label> constants = new ArrayList<Label>();
        
        boolean isGlobal() {
            return global;
        }
        
        void addLabel(Label label) {
            labels.add(label);
        }
        
        void addPendingLabel(String label) {
            pendingLabels.add(label);
        }
        
        void fixPendingLabels(String address) {
            for (var candidate : pendingLabels) {
                labels.add(new Label(candidate, address));
            }
            pendingLabels.clear();
        }
    }

    private static boolean beginLocalScope(Token token) {
        return token.type == TokenType.DIRECTIVE
                && (Directives.BLOCK.equals(token.text) || Directives.MACRO.equals(token.text));
    }

    private static boolean endLocalScope(Token token) {
        return token.type == TokenType.DIRECTIVE
                && (Directives.BEND.equals(token.text) || Directives.ENDM.equals(token.text));
    }

    private static void scanLine(ScanScope scope, Supplier<Token> nextToken) {
        var token = nextToken.get();
        if (token.type != TokenType.LINE_NUMBER) {
            return;
        }

        token = nextToken.get();
        if (token.type != TokenType.ADDRESS) {
            return;
        }
        var address = token.text;

        for (int i = 0; i < 4; i++) {
            token = nextToken.get();
            if (token.type != TokenType.VALUE) {
                return;
            }
        }
        token = nextToken.get();

        String label = null;
        if (token.type == TokenType.LABEL) {
            label = token.text;
            // consume the "label" token
            token = nextToken.get();
        }

        // Two cases:
        // 1) skip the white spaces after the label
        // 2) the line starts with white spaces, skip them
        if (token.type == TokenType.WHITESPACE) {
            token = nextToken.get();
        }

        if (label != null) {
            // collect global and local labels
            var assignment = addLabel(scope, label, token, nextToken);
            if (assignment && scope.global) {
                // collect only global assignments
                addAssignment(scope, label, token, nextToken);
            }
        }
        if (!address.isEmpty()) {
            scope.fixPendingLabels(address);
        }

        if (beginLocalScope(token)) {
            scope.global = false;
        } else if (endLocalScope(token)) {
            scope.global = true;
        }
    }

    private static boolean addLabel(ScanScope scope, String label, Token token, Supplier<Token> nextToken) {
        // label
        // label = value
        // label .macro or .segment
        boolean assignment = false;
        if (token.type == TokenType.DIRECTIVE) {
            switch (token.text) {
            case ".macro":
            case ".segment":
                // ignored
                break;
            case ".var":
                assignment = true;
                break;
            case ".include":
                scope.addPendingLabel(label);
                break;
            default:
                scope.addPendingLabel(label);
            }
        } else if (token.type == TokenType.OPERATOR && token.text.equals("=")) {
            assignment = true;
        } else {
            scope.addPendingLabel(label);
        }
        return assignment;
    }
    
    private static void addAssignment(ScanScope scope, String label, Token token, Supplier<Token> nextToken) {
        // label = value or label .var value
        token = nextToken.get();
        if (token.type == TokenType.WHITESPACE) {
            token = nextToken.get();
        }
        if (token.type != TokenType.CONSTANT) {
            return;
        }
        String value = token.text;
        // we handle simple assignments only, no binary/unary expressions!
        token = nextToken.get();
        if (token.type == TokenType.WHITESPACE) {
            token = nextToken.get();
        }
        if (token.type == TokenType.EOS || token.type == TokenType.COMMENT) {
            scope.constants.add(new Label(label, value));
        }        
        
    }
}
