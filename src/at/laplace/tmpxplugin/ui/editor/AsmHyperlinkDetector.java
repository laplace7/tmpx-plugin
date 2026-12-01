package at.laplace.tmpxplugin.ui.editor;

import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.hyperlink.AbstractHyperlinkDetector;
import org.eclipse.jface.text.hyperlink.IHyperlink;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.texteditor.ITextEditor;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.symbols.SymbolTableListener;

public class AsmHyperlinkDetector extends AbstractHyperlinkDetector {
    
    private record WordAndRegion(String word, IRegion region) {
    }
    
    @Override
    public IHyperlink[] detectHyperlinks(ITextViewer textViewer, IRegion region,
            boolean canShowMultipleHyperlinks) {

        int offset = region.getOffset();
        var wordAndRegion = findWord(textViewer.getDocument(), offset);
        if (wordAndRegion == null) {
            return null;
        }

        // TODO look up local symbols in current file
        IFile file = ASMUtils.getFileFromDocument(textViewer.getDocument());
        if (file == null) {
            return null;
        }
        
        var project = file.getProject();
        if (project == null) {
            return null;
        }
                
        var resolver = new SymbolResolver(wordAndRegion.word());
        SymbolTable.lookup(project, SymbolKind.values(), resolver);
        SymbolLocation target = resolver.getFoundSymbol();
        if (target == null) {
            return null;
        }

        // TODO remove line
        System.out.println("target " + target);
        return new IHyperlink[] { new DefinitionHyperlink(wordAndRegion.region, target) };
    }
    
    private static WordAndRegion
    findWord(IDocument document, int offset) {
        try {
            if (!TmpScanner.isWordPart(document.getChar(offset))) {
                return null;
            }
            
            var lineInfo = document.getLineInformationOfOffset(offset);
            if (lineInfo == null) {
                return null;
            }
            var text = document.get(lineInfo.getOffset(), lineInfo.getLength());
            int index = offset - lineInfo.getOffset();
            if (index < 0 || index >= lineInfo.getLength()) {
                return null;
            }
            int start = findWordStart(text, index);
            if (start == -1) {
                return null;
            }
            int end = findWordEnd(text, index);
            
            // TODO remove
            System.out.format("Index=%d, Line='%s', start=%d, end=%d%n", index, text, start, end);
            var word = text.substring(start, end + 1);
            // TODO remove
            System.out.println("Word = '" + word + "'");
            return new WordAndRegion(word, new Region(lineInfo.getOffset() + start, word.length()));
        } catch (BadLocationException e) {
            return null;
        }
    }
    
    private static int findWordStart(String text, int index) {
        while (index > 0 && TmpScanner.isWordPart(text.charAt(index - 1))) {
            index --;
        }
        if (TmpScanner.isWordStart(text.charAt(index))) {
            return index;
        }
        return -1;
    }

    private static int findWordEnd(String text, int index) {
        int length = text.length();
        while (index + 1 < length && TmpScanner.isWordPart(text.charAt(index + 1))) {
            index ++;
        }
        return index;
    }
    
    private static class SymbolResolver implements SymbolTableListener {

        private final String name;
        private SymbolLocation foundSymbol;
        
        SymbolResolver(String name) {
            this.name = name;
        }
        
        public SymbolLocation getFoundSymbol() {
            return foundSymbol;
        }
        
        @Override
        public boolean entry(IFile file, SymbolKind kind,
                List<SymbolLocation> locations) {
            for (var location : locations) {
                if (name.equals(location.name())) {
                    foundSymbol = location;
                    return false;
                }
            }
            return true;
        }
        
    }
        
    private record DefinitionHyperlink(IRegion region, SymbolLocation target) implements IHyperlink {

        @Override
        public IRegion getHyperlinkRegion() {
            return region;
        }

        @Override
        public String getTypeLabel() {
            return "Go to Definition";
        }

        @Override
        public String getHyperlinkText() {
            return "Open declaration of " + target.name();
        }

        @Override
        public void open() {
            openTargetInEditor(target);
        }
    }

    public static void openTargetInEditor(SymbolLocation target) {
        try {
            IWorkbenchPage page = PlatformUI.getWorkbench()
                    .getActiveWorkbenchWindow().getActivePage();
            IEditorPart part = IDE.openEditor(page, target.file(), true);
            if (part instanceof ITextEditor textEditor) {
                IDocument document = textEditor.getDocumentProvider().getDocument(textEditor.getEditorInput());
                if (document == null) {
                    return;
                }
                int offset = document.getLineOffset(target.line()) + target.column();
                int length = target.name().length();
                textEditor.selectAndReveal(offset, length);
            }
        } catch (Exception e) {
            // TODO log error
        }
    }
}
