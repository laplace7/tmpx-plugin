package at.laplace.tmpxplugin.symbols;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.core.runtime.Status;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.Position;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Directives;
import at.laplace.tmpxplugin.Messages;
import at.laplace.tmpxplugin.Patterns;

public class SymbolTree {

    private TreeObject root;
    private TreeObject labels;
    private TreeObject blocks;
    private TreeObject macros;
    private TreeObject consts;

    public SymbolTree() {
        root = new TreeObject("", null);
        labels = new TreeObject(Messages.TREEOBJECT_LABEL_NAME,
                TreeObjectType.ROOT_LABEL);
        root.addChild(labels);
        blocks = new TreeObject(Messages.TREEOBJECT_PROCEDURE_NAME,
                TreeObjectType.ROOT_BLOCK);
        root.addChild(blocks);
        macros = new TreeObject(Messages.TREEOBJECT_MACRO_NAME,
                TreeObjectType.ROOT_MACRO);
        root.addChild(macros);
        consts = new TreeObject(Messages.TREEOBJECT_CONST_NAME,
                TreeObjectType.ROOT_CONST);
        root.addChild(consts);
    }

    public TreeObject getRoot() {
        return root;
    }
    public TreeObject findSymbol(String name) {
        for (var group : root.getChildren()) {
            for (var symbol : group.getChildren()) {
                if (name.equals(symbol.getName())) {
                    return symbol;
                }
            }
        }
        return null;
    }

    public Position findSymbolPosition(String name) {
        var symbol = findSymbol(name);
        if (symbol != null && symbol.getData() instanceof Position pos) {
            return pos;
        }
        return null;
    }

    /**
     * Finds an existing TreeObject in the tree model.
     * 
     * @param treeobj
     *            The given TreeObject.
     * 
     * @return The TreeObject, if found. Or null if not found.
     */
    public TreeObject findEqualTreeObject(TreeObject treeobj) {
        if (treeobj == null) {
            return null;
        }

        if (blocks.equals(treeobj)) {
            return blocks;
        }

        if (macros.equals(treeobj)) {
            return macros;
        }

        if (labels.equals(treeobj)) {
            return labels;
        }

        if (consts.equals(treeobj)) {
            return consts;
        }

        var child = findChild(blocks, treeobj);
        if (child != null) {
            return child;
        }

        child = findChild(macros, treeobj);
        if (child != null) {
            return child;
        }

        child = findChild(labels, treeobj);
        if (child != null) {
            return child;
        }

        child = findChild(consts, treeobj);
        if (child != null) {
            return child;
        }

        return null;
    }

    private static TreeObject findChild(TreeObject tree, Object object) {
        Object[] o = tree.getChildren();

        for (int i = 0; i < o.length; i++) {
            if (o[i] instanceof TreeObject to) {
                if (to.equals(object)) {
                    return to;
                }
            }
        }
        return null;
    }

    public List<String> getLabels() {

        List<String> list = getChildren(labels, TreeObjectType.LABEL);
        Collections.sort(list);

        return list;
    }

    public List<String> getConsts() {

        List<String> list = getChildren(consts, TreeObjectType.CONST);
        Collections.sort(list);

        return list;
    }

    public List<String> getBlocks() {

        List<String> list = getChildren(blocks, TreeObjectType.BLOCK);
        Collections.sort(list);
        return list;
    }

    public List<String> getMacros() {

        List<String> list = getChildren(macros, TreeObjectType.MACRO);

        Collections.sort(list);
        return list;
    }

    private List<String> getChildren(TreeObject treeObject,
            TreeObjectType type) {
        List<String> list = new ArrayList<String>();
        for (TreeObject child : treeObject.getChildren()) {
            list.add(child.getName());
        }
        return list;
    }

    private void parseDefine(Set<String> names, String stringLineLower,
            String stringLine, int lineOffset) {
        boolean isVar = stringLineLower.contains(Directives.VAR);
        if (stringLineLower.contains(Directives.ASSIGNMENT) || isVar) {
            var matcher = Patterns.CONSTVAR_PATTERN.matcher(stringLine);

            if (matcher.matches()) {
                var name = matcher.group(1);
                names.add(name);
                var value = matcher.group(3);
                var op = isVar ? Directives.ASSIGNMENT : Directives.VAR;
                var displayName = "%s %s %s".formatted(name, op, value);
                var child = new TreeObject2(name, displayName,
                        TreeObjectType.CONST);
                child.setData(new Position(lineOffset, name.length()));

                consts.addChild(child);
            }
        }
    }

    private void parseBlock(Set<String> names, String previousLine,
            String stringLineLower, int prevLineOffset) {
        if (previousLine != null && stringLineLower.contains(Directives.BLOCK)) {
            var matcher = Patterns.BLOCK_PATTERN.matcher(previousLine);

            if (matcher.find()) {
                var name = matcher.group(1);
                names.add(name);
                var child = new TreeObject(name, TreeObjectType.BLOCK);
                child.setData(new Position(prevLineOffset, name.length()));

                blocks.addChild(child);
            }
        }
    }

    private void parseMacro(Set<String> names, String stringLine,
            int lineOffset) {
        if (stringLine.contains(Directives.MACRO) || stringLine.contains(Directives.SEGMENT)) {
            var matcher = Patterns.MACRO_PATTERN.matcher(stringLine);

            if (matcher.find()) {
                var name = matcher.group(1);
                names.add(name);
                var child = new TreeObject(name, TreeObjectType.MACRO);
                child.setData(new Position(lineOffset, name.length()));
                macros.addChild(child);
            }
        }
    }

    private void parseLabel(Set<String> names, String stringLine,
            int lineOffset) {
        var matcher = Patterns.LABEL_PATTERN.matcher(stringLine);
        if (matcher.matches()) {
            var name = matcher.group(1);
            if (names.contains(name)) {
                return;
            }
            var child = new TreeObject(name, TreeObjectType.LABEL);
            child.setData(new Position(lineOffset, name.length()));
            labels.addChild(child);
        }
    }

    /**
     * Parse the new input and build up the tree.
     */
    public void parse(IDocument document) {
        blocks.setChildren(null);
        macros.setChildren(null);
        labels.setChildren(null);
        consts.setChildren(null);

        if (document != null) {
            var names = new HashSet<String>();
            int lines = document.getNumberOfLines();
            int prevLineOffset, lineOffset, linelen;
            String previousLine = "";
            String stringLine = "";
            String stringLineLower = "";

            prevLineOffset = 0;
            lineOffset = 0;

            for (int line = 0; line < lines; line++) {
                try {
                    lineOffset = document.getLineOffset(line);
                    linelen = document.getLineLength(line);
                    stringLine = document.get(lineOffset, linelen);

                    stringLineLower = stringLine.toLowerCase();

                    parseDefine(names, stringLineLower, stringLine, lineOffset);
                    parseBlock(names, previousLine, stringLineLower,
                            prevLineOffset);
                    parseMacro(names, stringLine, lineOffset);
                    parseLabel(names, previousLine, prevLineOffset);
                } catch (BadLocationException e) {
                    Activator.getDefault().getLog()
                            .log(new Status(Status.ERROR, Constants.PLUGIN_ID,
                                    Status.OK, Messages.BADLOCATION_ERROR, e));
                } finally {
                    previousLine = stringLine;
                    prevLineOffset = lineOffset;
                }
            }
            parseLabel(names, previousLine, prevLineOffset);
        }
    }

    private static class TreeObject2 extends TreeObject {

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
}
