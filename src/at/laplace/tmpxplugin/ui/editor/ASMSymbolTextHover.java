package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextHover;
import org.eclipse.jface.text.ITextViewer;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.symbols.SymbolUtil;

public class ASMSymbolTextHover implements ITextHover {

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

        }

        var project = ASMUtils.getProjectFromDocument(textViewer.getDocument());
        if (project == null) {
            return null;
        }

        SymbolLocation target = SymbolTable.find(project, SymbolKind.values(),
                wordAndRegion.word());
        if (target == null) {
            return null;
        }
        
        if (target.data() == null) {
            return String.format("'%s'%nFile '%s'", target.name(),
                    target.file());
            
        }

        return String.format("'%s' = '%s'%nFile '%s'", target.name(),
                target.data(), target.file());
    }

}