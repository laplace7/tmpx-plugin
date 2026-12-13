package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.core.runtime.Status;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.hyperlink.AbstractHyperlinkDetector;
import org.eclipse.jface.text.hyperlink.IHyperlink;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.eclipse.ui.texteditor.ITextEditor;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Messages;
import at.laplace.tmpxplugin.symbols.ProjectSourceFilter;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.symbols.SymbolUtil;

public class ASMHyperlinkDetector extends AbstractHyperlinkDetector {

    private final ASMEditor editor;

    public ASMHyperlinkDetector(ASMEditor editor) {
        this.editor = editor;
    }

    @Override
    public IHyperlink[] detectHyperlinks(ITextViewer textViewer, IRegion region,
            boolean canShowMultipleHyperlinks) {

        var document = textViewer.getDocument();
        int offset = region.getOffset();
        var link = detect(editor, document, offset);
        if (link != null) {
            return new IHyperlink[] { link };
        }
        return null;
    }
    
    public static IHyperlink detect(ASMEditor editor, IDocument document, int offset) {
        var wordAndRegion = SymbolUtil.findWord(document,
                offset);
        if (wordAndRegion == null) {
            return null;
        }

        var word = wordAndRegion.word();
        var wordRegion = wordAndRegion.region();

        var tree = editor.getSymbolTree();
        var symbolPosition = tree.findSymbolPosition(wordAndRegion.word(), wordAndRegion.region().getOffset());
        if (symbolPosition != null) {
            return new LocalLink(editor, word, wordRegion, symbolPosition);
        }

        var project = ASMUtils.getProjectFromDocument(document);
        if (project == null) {
            return null;
        }

        var target = SymbolTable.getInstance().find(project, ProjectSourceFilter.of(project), 
                SymbolKind.values(), word);
        if (target == null) {
            return null;
        }

        return new DefinitionHyperlink(wordRegion, target);
    }

    private record LocalLink(ASMEditor editor, String name, IRegion region,
            Position target) implements IHyperlink {

        @Override
        public IRegion getHyperlinkRegion() {
            return region;
        }

        @Override
        public String getTypeLabel() {
            return Messages.GO_TO_DECLARATION_LABEL;
        }

        @Override
        public String getHyperlinkText() {
            return Messages.GO_TO_DECLARATION_TEXT.formatted(name);
        }

        @Override
        public void open() {
            try {
                var offset = target.getOffset();
                var length = target.getLength();
                editor.selectAndReveal(offset, length);
            } catch (Exception e) {
                Activator.getDefault().getLog().log(
                        new Status(Status.ERROR, Constants.PLUGIN_ID, Status.OK,
                                "Open link error", e));
            }
        }
    }

    private record DefinitionHyperlink(IRegion region, SymbolLocation target)
            implements IHyperlink {

        @Override
        public IRegion getHyperlinkRegion() {
            return region;
        }

        @Override
        public String getTypeLabel() {
            return Messages.GO_TO_DECLARATION_LABEL;
        }

        @Override
        public String getHyperlinkText() {
            return Messages.GO_TO_DECLARATION_TEXT.formatted(target.name());
        }

        @Override
        public void open() {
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
                Activator.getDefault().getLog().log(
                        new Status(Status.ERROR, Constants.PLUGIN_ID, Status.OK,
                                "Open link error", e));
            }
        }
    }
}
