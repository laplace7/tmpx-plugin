package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextHover;
import org.eclipse.jface.text.ITextViewer;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.symbols.ProjectSourceFilter;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.symbols.SymbolUtil;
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

        var word = wordAndRegion.word();
        int offset = wordAndRegion.region().getOffset();
        var symbol = editor.getSymbolTree().findSymbol(word, offset);
        if (symbol != null) {
            return "%s%s%n%nFile: This file.".formatted(getName(symbol.getType()), symbol.toString());
        }

        var project = ASMUtils.getProjectFromDocument(textViewer.getDocument());
        if (project == null) {
            return null;
        }

        SymbolLocation target = SymbolTable.getInstance().find(project, ProjectSourceFilter.of(project),
                SymbolKind.values(), wordAndRegion.word());
        if (target == null) {
            return null;
        }

        if (target.data() == null) {
            return String.format("%s%s%n%nFile: %s", getName(target.kind()), target.name(),
                    target.file());

        }

        return String.format("%s%s = %s%n%nFile: %s", getName(target.kind()), target.name(),
                target.data(), target.file());
    }
    
    private static String getName(TreeObjectType type) {
        return switch(type) {
        case BLOCK -> "Block: ";
        case CONST -> "Define: ";
        case LABEL -> "Label: ";
        case MACRO -> "Macro: ";
        default -> "";
        };
    }
    
    private static String getName(SymbolKind kind) {
        return switch(kind) {
        case BLOCK -> "Block: ";
        case CONST -> "Define: ";
        case LABEL -> "Label: ";
        case MACRO -> "Macro: ";
        default -> "";        
        };
    }

}