package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.hyperlink.AbstractHyperlinkDetector;
import org.eclipse.jface.text.hyperlink.IHyperlink;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.texteditor.ITextEditor;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.symbols.SymbolUtil;

public class AsmHyperlinkDetector extends AbstractHyperlinkDetector {

    @Override
    public IHyperlink[] detectHyperlinks(ITextViewer textViewer, IRegion region,
            boolean canShowMultipleHyperlinks) {

        int offset = region.getOffset();
        var wordAndRegion = SymbolUtil.findWord(textViewer.getDocument(), offset);
        if (wordAndRegion == null) {
            return null;
        }

        // TODO look up local symbols in current file
        var project = ASMUtils.getProjectFromDocument(textViewer.getDocument());
        if (project == null) {
            return null;
        }

        var word = wordAndRegion.word();
        var target = SymbolTable.find(project, SymbolKind.values(), word);
        if (target == null) {
            return null;
        }

        // TODO remove line
        System.out.println("target " + target);
        return new IHyperlink[] {
                new DefinitionHyperlink(wordAndRegion.region(), target) };
    }

    private record DefinitionHyperlink(IRegion region, SymbolLocation target)
            implements IHyperlink {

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
                IDocument document = textEditor.getDocumentProvider()
                        .getDocument(textEditor.getEditorInput());
                if (document == null) {
                    return;
                }
                int offset = document.getLineOffset(target.line())
                        + target.column();
                int length = target.name().length();
                textEditor.selectAndReveal(offset, length);
            }
        } catch (Exception e) {
            // TODO log error
        }
    }
}
