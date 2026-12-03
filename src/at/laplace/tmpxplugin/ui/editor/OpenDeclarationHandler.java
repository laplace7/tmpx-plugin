package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.texteditor.ITextEditor;

public class OpenDeclarationHandler extends AbstractHandler {

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        IEditorPart editorPart = HandlerUtil.getActiveEditor(event);
        if (!(editorPart instanceof ITextEditor textEditor)) {
            return null;
        }

        ISelection selection = textEditor.getSelectionProvider().getSelection();
        if (!(selection instanceof ITextSelection textSelection)) {
            return null;
        }
        
        if (!(editorPart instanceof ASMEditor editor)) {
            return null;
        }

        IDocument doc = textEditor.getDocumentProvider().getDocument(textEditor.getEditorInput());
        int offset = textSelection.getOffset();
        var link = ASMHyperlinkDetector.detect(editor, doc, offset);
        if (link != null) {
            link.open();
        }
        return null;
    }
}
