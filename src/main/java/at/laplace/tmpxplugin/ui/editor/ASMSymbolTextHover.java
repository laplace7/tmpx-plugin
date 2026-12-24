package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.core.resources.IProject;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextHover;
import org.eclipse.jface.text.ITextViewer;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.symbols.DebugSymbols;
import at.laplace.tmpxplugin.symbols.ProjectSourceFilter;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.symbols.SymbolTree.ScopeTreeObject;
import at.laplace.tmpxplugin.symbols.SymbolUtil;
import at.laplace.tmpxplugin.symbols.TreeObject;
import at.laplace.tmpxplugin.symbols.TreeObjectType;

public class ASMSymbolTextHover implements ITextHover {

    private final ASMEditor editor;

    public ASMSymbolTextHover(ASMEditor editor) {
        this.editor = editor;
    }

    @Override
    public IRegion getHoverRegion(ITextViewer textViewer, int offset) {
        var wordAndRegion = SymbolUtil.findWord(textViewer.getDocument(),
                offset);
        return wordAndRegion != null ? wordAndRegion.region() : null;
    }

    @Override
    public String getHoverInfo(ITextViewer textViewer, IRegion hoverRegion) {
        if (hoverRegion == null) {
            return null;
        }

        var wordAndRegion = SymbolUtil.findWord(textViewer.getDocument(),
                hoverRegion.getOffset());
        if (wordAndRegion == null) {
            return null;
        }
        
        var project = ASMUtils.getProjectFromDocument(textViewer.getDocument());
        var word = wordAndRegion.word();
        int offset = wordAndRegion.region().getOffset();
        var symbol = editor.getSymbolTree().findSymbol(word, offset);
        if (symbol != null) {
            var qualifiedName = qualifiedName(symbol);
            var debugInfo = getDebugInfo(project, qualifiedName);
            return "%s%s%s%n%nFile: This file."
                    .formatted(getName(symbol.getType()), qualifiedName, debugInfo);
        }

        if (project == null) {
            return null;
        }

        // external symbols
        SymbolLocation target = SymbolTable.getInstance().find(project,
                ProjectSourceFilter.of(project), wordAndRegion.word());
        if (target == null) {
            return null;
        }

        var debugInfo = getDebugInfo(project, word);
        if (target.data() == null) {
            return String.format("%s%s%s%n%nFile: %s", getName(target.kind()),
                    target.name(), debugInfo, target.file());
        }

        return String.format("%s%s = %s%n%nFile: %s", getName(target.kind()),
                target.name(), target.data(), target.file());
    }

    private String qualifiedName(TreeObject symbol) {
        var name = symbol.getName();
        var parent = symbol.getParent();
        while (parent instanceof ScopeTreeObject scope) {
            name = scope.getName() + "." + name;
            parent = parent.getParent();
        }
        return name;
    }
    
    private String getDebugInfo(IProject project, String name) {
        var symbol = DebugSymbols.findSymbol(project, name);
        if (symbol == null || symbol.kind() != SymbolKind.LABEL) {
            return "";
        }
        // Note: Constant values are part of the regular symbol table/tree
        var address = symbol.value();
        return "%nAddress: $%04x (%d)".formatted(address, address);
    }

    private static String getName(TreeObjectType type) {
        return switch (type) {
        case BLOCK -> "Block: ";
        case CONST -> "Define: ";
        case LABEL -> "Label: ";
        case MACRO -> "Macro: ";
        default -> "";
        };
    }

    private static String getName(SymbolKind kind) {
        return switch (kind) {
        case BLOCK -> "Block: ";
        case CONST -> "Define: ";
        case LABEL -> "Label: ";
        case MACRO -> "Macro: ";
        default -> "";
        };
    }

}