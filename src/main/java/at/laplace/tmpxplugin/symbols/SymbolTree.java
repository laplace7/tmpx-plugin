package at.laplace.tmpxplugin.symbols;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import org.eclipse.core.runtime.Status;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.viewers.IElementComparer;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Directives;
import at.laplace.tmpxplugin.Messages;
import at.laplace.tmpxplugin.scanner.Parser;
import at.laplace.tmpxplugin.scanner.Token;
import at.laplace.tmpxplugin.scanner.TokenType;

public class SymbolTree {

    @FunctionalInterface
    public static interface SymbolTreeListener<T> {
        T visit(TreeObject object);
    }
    
    private TreeObject root;

    public SymbolTree() {
        root = new TreeObject("", null);
    }

    public TreeObject getRoot() {
        return root;
    }
    
    static class NearestResult {
        int distance;
        TreeObject found;
    }
    
    private static class NearestClosure {
        ScopeTreeObject scopeObject;
    }
    
    public List<String> getSymbolsInScope(int offset, Predicate<TreeObjectType> predicate) {
        var symbols = new ArrayList<String>();
        var object = findNearest(offset);
        if (object == null) {
            return symbols;
        }
        
        if (object != root && !object.contains(offset)) {
            object = object.getParent();
        }
        
        while (object != null) {
            for (var child : object.getChildrenList()) {
                if (predicate.test(child.getType())) {
                    symbols.add(child.getName());
                }
            }
            object = object.getParent();
        };
            
        return symbols;
    }
    
    public TreeObject findNearest(int offset) {
        final NearestClosure closure = new NearestClosure();
        var exactMatch = accept(root, (item) -> {
            if (item instanceof ScopeTreeObject scope && contains(scope, offset)) {
                closure.scopeObject = scope;
            }
            
            if (contains(item, offset)) {
                return item;
            }
            return null;
        });
        if (exactMatch != null) {
            return exactMatch;
        }        
        return closure.scopeObject == null ? root : closure.scopeObject;
    }
    
    private static boolean contains(TreeObject object, int offset) {
        var position = object.getPosition();
        return position != null && position.getOffset() <= offset && offset <= position.getOffset() + position.getLength();
    }
    
    private static boolean contains(ScopeTreeObject object, int offset) {
        var position = object.getPosition();
        return position != null && position.getOffset() <= offset && offset <= object.endOffset;
    }
    
    public <T> T accept(SymbolTreeListener<T> listener) {
        for (var child : root.getChildrenList()) {
            var r = accept(child, listener);
            if (r != null) {
                return r;
            }
        }
        return null;
    }
    
    private static <T> T accept(TreeObject object, SymbolTreeListener<T> listener) {
        var result = listener.visit(object);
        if (result != null) {
            return result;
        }
        for (var child : object.getChildrenList()) {
            result = accept(child, listener);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
    
    public TreeObject findSymbol(String name, int offset) {
        return findSymbol(root, name, offset);
    }

    private static TreeObject findSymbol(TreeObject parent, String name, int offset) {
        boolean visitChildrenFirst = true;
        if (parent instanceof ScopeTreeObject scope) {
            visitChildrenFirst = contains(scope, offset);
        }

        if (visitChildrenFirst) {
            // depth-first
            for (var child : parent.getChildrenList()) {
                var found = findSymbol(child, name, offset);
                if (found != null) {
                    return found;
                }
            }
        }
        
        if (parent.getName().equals(name)) {
            return parent;
        }
        
        if (!visitChildrenFirst) {
            // only flat
            for (var child : parent.getChildrenList()) {
                if (child.getName().equals(name)) {
                    return child;
                }
            }
        }
        
        return null;
    }

    public Position findSymbolPosition(String name, int offset) {
        var symbol = findSymbol(name, offset);
        if (symbol != null && symbol.getPosition() != null) {
            return symbol.getPosition();
        }
        return null;
    }

    public TreeObject[] getGroups(TreeObjectType... types) {
        var groups = new ArrayList<TreeObject>(types.length);
        int order = 0;
        for (var type : types) {
            groups.add(createGroup(type, order++));
        }
        fillGroups(root, groups, types);
        var iterator = groups.iterator();
        while (iterator.hasNext()) {
            var group = iterator.next();
            if (group.getChildrenList().isEmpty()) {
                iterator.remove();
            }
        }
        return groups.toArray(new TreeObject[0]);
    }

    private static TreeObject createGroup(TreeObjectType type, int order) {
        return switch (type) {
        case LABEL -> new GroupTreeObject(Messages.TREEOBJECT_LABEL_NAME,
                    TreeObjectType.ROOT_LABEL, order);
        case CONST -> new GroupTreeObject(Messages.TREEOBJECT_CONST_NAME,
                TreeObjectType.ROOT_CONST, order);
        case BLOCK -> new GroupTreeObject(Messages.TREEOBJECT_PROCEDURE_NAME,
                TreeObjectType.ROOT_BLOCK, order);
        case MACRO -> new GroupTreeObject(Messages.TREEOBJECT_MACRO_NAME,
                TreeObjectType.ROOT_MACRO, order);
        default -> throw new IllegalArgumentException();
        };        
    }
    
    private static void fillGroups(TreeObject root, ArrayList<TreeObject> groups,
            TreeObjectType[] types) {
        for (int i = 0; i < types.length; i ++) {
            var type = types[i];
            if (root.getType() == type) {
                groups.get(i).addChild(root);
                return;
            }
        }
        
        for (var child : root.getChildrenList()) {
            fillGroups(child, groups, types);
        }
    }

    /**
     * Parse the new input and build up the tree.
     */
    public void parse(IDocument document) {
        root.setChildren(null);
        LocalSymbolParser parser = new LocalSymbolParser(root);
        
        if (document != null) {
            int lines = document.getNumberOfLines();

            for (int line = 0; line < lines; line++) {
                try {
                    var offset = document.getLineOffset(line);
                    var length = document.getLineLength(line);
                    var text = document.get(offset, length);
                    parser.parseLine(text, offset);
                } catch (BadLocationException e) {
                    Activator.getDefault().getLog()
                            .log(new Status(Status.ERROR, Constants.PLUGIN_ID,
                                    Status.OK, Messages.BADLOCATION_ERROR, e));
                } finally {
                }
            }
            parser.done();
        }
    }
    
    private static record Scope(TreeObject container, String expectedEndName, int startOffset, boolean blockAllowed, Scope parent) {
    }
    
    private static record Label(String name, int offset) {
    }

    private static class LocalSymbolParser extends Parser {

        private final List<Label> pendingLabels;
        private final StringBuilder builder;
        private Scope scope;
        
        public LocalSymbolParser(TreeObject root) {
            pendingLabels = new ArrayList<SymbolTree.Label>();
            builder = new StringBuilder();
            scope = new Scope(root, null, 0, true, null);
        }
        
        public void parseLine(String line, int lineOffset) {
            init(line);

            if (t.type == TokenType.EOS) {
                return;
            }
            
            Label label = null;
            // optional label starts at begin of line
            if (t.type == TokenType.LABEL) {
                label = new Label(t.text, lineOffset + t.column);
                next();
            } else if (t.type == TokenType.COMMENT) {
                // postpone decision between label and block to next line
                return;
            }

            if (t.type == TokenType.OPERATOR && "=".equals(t.text) ||
                    t.type == TokenType.DIRECTIVE && Directives.VAR.equals(t.text)) {
                appendPending();
                appendConst(label, t.text);
                return;
            }
            
            if (t.type == TokenType.DIRECTIVE && (Directives.MACRO.equals(t.text) || Directives.SEGMENT.equals(t.text))) {
                appendPending();
                appendMacro(label, t, lineOffset);
                return;
            }

            if (scope.blockAllowed && t.type == TokenType.DIRECTIVE && Directives.BLOCK.equals(t.text)) {
                if (label == null && !pendingLabels.isEmpty()) {
                    label = pendingLabels.remove(pendingLabels.size() - 1);
                }
                appendPending();
                appendBlock(label, t, lineOffset);
                return;
            }
            
            if (t.type == TokenType.DIRECTIVE && t.text.equals(scope.expectedEndName)) {
                if (label != null) {
                    pendingLabels.add(label);
                }
                appendPending();
                if (scope.container instanceof ScopeTreeObject scopeObject) {
                    scopeObject.endOffset = lineOffset + line.length();
                }
                scope = scope.parent;
                return;
            }
                        
            appendPending();
            if (label != null) {
                pendingLabels.add(label);
            }
        }
        
        private void appendConst(Label label, String operator) {
            if (label == null) {
                return;
            }
            next(KEEP_WHITESPACE_TOKEN);
            builder.setLength(0);
            while (t.type != TokenType.EOS && t.type != TokenType.COMMENT) {
                builder.append(t.text);
                next(KEEP_WHITESPACE_TOKEN);
            }
            var value = builder.toString().stripTrailing();
            var displayName = "%s %s %s".formatted(label.name, operator, value);
            var object = new TreeObject2(label.name, displayName, TreeObjectType.CONST);
            object.setParent(scope.container);
            object.setPosition(new Position(label.offset, label.name.length()));
            scope.container.addChild(object);
        }
        
        private void appendMacro(Label label, Token token, int lineOffset) {
            var macro = new ScopeTreeObject(label != null ? label.name : "<Unnamed>", TreeObjectType.MACRO);
            macro.setParent(scope.container);
            if (label == null) {
                macro.setPosition(new Position(lineOffset + token.column, token.text.length()));
            } else {
                macro.setPosition(new Position(label.offset, label.name.length()));
            }
            var container = scope.container;
            if (Directives.MACRO.equals(t.text)) {
                container = macro;
            }
            scope.container.addChild(macro);
            scope = new Scope(container, Directives.ENDM, label != null ? label.offset : lineOffset, false, scope);
        }
        
        private void appendBlock(Label label, Token token, int lineOffset) {
            var block = new ScopeTreeObject(label != null ? label.name : "<Unnamed>", TreeObjectType.BLOCK);
            block.setParent(scope.container);
            if (label == null) {
                block.setPosition(new Position(lineOffset + token.column, token.text.length()));
            } else {
                block.setPosition(new Position(label.offset, label.name.length()));
            }
            scope.container.addChild(block);
            scope = new Scope(block, Directives.BEND, label != null ? label.offset : lineOffset, true, scope);
        }
        
        public void appendPending() {
            for (var label : pendingLabels) {
                var object = new TreeObject(label.name, TreeObjectType.LABEL);
                object.setParent(scope.container);
                object.setPosition(new Position(label.offset, label.name.length()));
                scope.container.addChild(object);
            }
            pendingLabels.clear();
        }
        
        public void done() {
            appendPending();
        }
    }

    public static class TreeObject2 extends TreeObject {

        private final String displayName;

        public TreeObject2(String name, String displayName,
                TreeObjectType type) {
            super(name, type);
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }
    
    public static class ScopeTreeObject extends TreeObject {
        
        public int endOffset;

        public ScopeTreeObject(String name, TreeObjectType type) {
            super(name, type);
        }
        
        @Override
        public boolean contains(int offset) {
            return getPosition().getOffset() <= offset && offset < endOffset;
        }

    }
    
    public static class GroupTreeObject extends TreeObject {
        
        int order;
        
        public GroupTreeObject(String name, TreeObjectType type, int order) {
            super(name, type);
            this.order = order;
        }
        
        public int getOrder() {
            return order;
        }
    }
    
    public static class ElementComparer implements IElementComparer {

        @Override
        public boolean equals(Object a, Object b) {
            if (a instanceof TreeObject x && b instanceof TreeObject y) {
                return elementEquals(x, y);
            }
            return a == b;
        }
        
        private boolean elementEquals(TreeObject a, TreeObject b) {
            if (a == null) {
                return b == null;
            } else if (b == null) {
                return false;
            }
            if (!elementEquals(a.getParent(), b.getParent())) {
                return false;
            }
            if (a.getType() != b.getType()) {
                return false;
            }
            // TreeObject2 are identified by name on purpose
            return a.getName().equals(b.getName());
        }

        @Override
        public int hashCode(Object element) {
            if (element instanceof TreeObject t) {
                return elementHashCode(t);
            }
            return element.hashCode();
        }
        
        
        private static int elementHashCode(TreeObject t) {
            if (t == null) {
                return 1;
            }
            return elementHashCode(t.getParent()) * 31 + Objects.hash(t.getName(), t.getType());
        }
    }
}
