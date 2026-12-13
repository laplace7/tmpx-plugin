package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.handlers.HandlerUtil;

public class FormatCodeHandler extends AbstractHandler {

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        IEditorPart editor = HandlerUtil.getActiveEditor(event);
        if (editor == null) {
            return null;
        }
        ITextOperationTarget target = editor.getAdapter(ITextOperationTarget.class);
        if (target != null && target.canDoOperation(ISourceViewer.FORMAT)) {
            target.doOperation(ISourceViewer.FORMAT);
        }
        return null;
    }
}
