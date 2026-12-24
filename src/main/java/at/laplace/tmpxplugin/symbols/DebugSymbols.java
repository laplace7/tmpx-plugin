package at.laplace.tmpxplugin.symbols;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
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
import at.laplace.tmpxplugin.ui.debug.ExpressionParser;

/**
 * The debug symbols extracted from a list file.
 * <ul>
 * <li>Simple hexadecimal, binary and decimal values from definitions ('=', '.var').</li>
 * <li>Addresses of labels.</li>
 * </ul>
 * Local definitions and labels are qualified by block name.
 * <p>
 * Limitations: One list file per project is supported only.
 * </p>
 */
public class DebugSymbols {
    
    public record DebugSymbol(SymbolKind kind, String name, Integer value) {
    }
    
    private static final Map<String, Map<String, DebugSymbol>> byProject = new ConcurrentHashMap<>();

    private IScope scope;
    private Supplier<Token> nextToken;

    public static void replaceSymbols(IProject project, GlobalScope scope) {
        var symbols = new HashMap<String, DebugSymbol>();
        for (var constant : scope.constants) {
            Integer value = constant.asValue();
            if (value != null) {
                symbols.put(constant.name, new DebugSymbol(SymbolKind.CONST, constant.name, value));
            }
        }

        for (var label : scope.labels) {
            Integer address;
            if (label.valueIsAddress()
                    && (address = label.asAddress()) != null) {
                symbols.put(label.name, new DebugSymbol(SymbolKind.LABEL, label.name, address));
            }
        }
        byProject.put(key(project), symbols);
    }

    public static void clear() {
        byProject.clear();
    }

    public static void removeSymbols(IProject project) {
        byProject.remove(key(project));
    }

    static String key(IProject project) {
        return project.getName();
    }
    
    public static DebugSymbol findSymbol(IProject project, String symbol) {
        var symbols = byProject.get(key(project));
        if (symbols != null) {
            return symbols.get(symbol);
        }
        return null;
    }

    public GlobalScope read(IFile input, IProgressMonitor monitor) {
        var scanner = new StringScanner();
        ITokenFactory<Token> tokenFactory = new ReuseTokenFactory();
        var tokenizer = new TmpScanner<Token>(tokenFactory);
        nextToken = () -> tokenizer.scanSymbolFile(scanner);
        var globalScope = new GlobalScope();
        scope = globalScope;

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
                scanLine();
            }
            return globalScope;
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

        /**
         * @return Address from list file
         */
        public Integer asAddress() {
            try {
                return Integer.valueOf(value, 16);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        /**
         * Returns the assigned value. Expressions are not evaluated. Simple
         * numeric values are supported only (hexadecimal-, binary- and decimal
         * numbers).
         * 
         * @return the value assigned to a label using '=' or '.var'.
         */
        public Integer asValue() {
            try {
                return ExpressionParser.valueOf(value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    private static interface IScope {
        boolean isGlobal();

        IScope parent();

        void addConstant(String name, String value);

        void addPendingLabel(String label);

        String lastPendingLabel();

        void fixPendingLabels(Deque<String> prefix, String address);

        boolean beginLocalScope(Token token);

        boolean endLocalScope(Token token);
    }

    public static class GlobalScope implements IScope {
        // local scopes are between: .block ... .bend and .macro ... .endm
        private List<String> pendingLabels = new ArrayList<String>();
        private List<Label> labels = new ArrayList<Label>();
        private List<Label> constants = new ArrayList<Label>();

        @Override
        public IScope parent() {
            return null;
        }

        public List<Label> labels() {
            return labels;
        }

        public List<Label> constants() {
            return constants;
        }

        public boolean isGlobal() {
            return true;
        }

        public void addConstant(String name, String value) {
            constants.add(new Label(name, value));
        }

        public void addPendingLabel(String label) {
            pendingLabels.add(label);
        }

        @Override
        public String lastPendingLabel() {
            int size = pendingLabels.size();
            return size > 0 ? pendingLabels.get(size - 1) : null;
        }

        public void fixPendingLabels(Deque<String> prefix, String address) {
            for (var candidate : pendingLabels) {
                var name = label(prefix, candidate);
                labels.add(new Label(name, address));
            }
            pendingLabels.clear();
        }

        private static String label(Deque<String> prefix, String name) {
            if (prefix == null) {
                return name;
            }
            var last = prefix.getLast();
            if (last.equals(name)) {
                // the address of a block is inside its block,
                // therefore we do not join the duplicate 'name'
                return prefix.stream().collect(Collectors.joining("."));
            }
            return prefix.stream().collect(Collectors.joining(".")) + "."
                    + name;
        }

        public boolean beginLocalScope(Token token) {
            return token.type == TokenType.DIRECTIVE
                    && (Directives.BLOCK.equals(token.text)
                            || Directives.MACRO.equals(token.text)
                            || Directives.SEGMENT.equals(token.text));
        }

        public boolean endLocalScope(Token token) {
            return token.type == TokenType.DIRECTIVE
                    && (Directives.BEND.equals(token.text)
                            || Directives.ENDM.equals(token.text));
        }

    }

    public static class LocalScope implements IScope {

        private final IScope parent;
        private final String label;
        private boolean blockScope;

        LocalScope(IScope parent, String label, String directive) {
            this.parent = parent;
            this.label = label;
            blockScope = Directives.BLOCK.equals(directive);
        }

        @Override
        public IScope parent() {
            return parent;
        }

        @Override
        public boolean isGlobal() {
            return false;
        }

        @Override
        public void addConstant(String name, String value) {
            parent.addConstant(name, value);
        }

        @Override
        public void addPendingLabel(String label) {
            parent.addPendingLabel(label);
        }

        @Override
        public String lastPendingLabel() {
            return parent.lastPendingLabel();
        }

        @Override
        public void fixPendingLabels(Deque<String> prefix, String address) {
            if (prefix == null) {
                prefix = new LinkedList<String>();
            }
            prefix.addFirst(label);
            parent.fixPendingLabels(prefix, address);
        }

        public boolean beginLocalScope(Token token) {
            if (token.type != TokenType.DIRECTIVE) {
                return false;
            }

            if (blockScope && Directives.BLOCK.equals(token.text)) {
                return true;
            }
            return Directives.MACRO.equals(token.text)
                    || Directives.SEGMENT.equals(token.text);
        }

        public boolean endLocalScope(Token token) {
            if (token.type != TokenType.DIRECTIVE) {
                return false;
            }
            if (blockScope) {
                return Directives.BEND.equals(token.text);
            }
            return Directives.ENDM.equals(token.text);
        }

    }

    private void scanLine() {
        var token = nextToken.get();
        if (token.type != TokenType.LINE_NUMBER) {
            return;
        }

        token = nextToken.get();
        if (token.type != TokenType.ADDRESS) {
            return;
        }
        var address = token.text;

        token = nextToken.get();
        for (int i = 0; i < 4; i++) {
            if (token.type != TokenType.VALUE) {
                return;
            }
            token = nextToken.get();
        }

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
            if (assignment && scope.isGlobal()) {
                // collect only global assignments
                addAssignment(scope, label, token, nextToken);
            }
        }

        if (label == null) {
            label = scope.lastPendingLabel();
        }

        if (!address.isEmpty()) {
            scope.fixPendingLabels(null, address);
        }

        if (scope.beginLocalScope(token)) {
            scope = new LocalScope(scope, label, token.text);
        } else if (scope.endLocalScope(token)) {
            scope = scope.parent();
        }
    }

    private static boolean addLabel(IScope scope, String label, Token token,
            Supplier<Token> nextToken) {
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

    private static void addAssignment(IScope scope, String label, Token token,
            Supplier<Token> nextToken) {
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
            scope.addConstant(label, value);
        }

    }
}
