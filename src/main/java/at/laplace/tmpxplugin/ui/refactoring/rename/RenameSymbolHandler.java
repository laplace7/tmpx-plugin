package at.laplace.tmpxplugin.ui.refactoring.rename;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.resources.IProject;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.ltk.ui.refactoring.RefactoringWizardOpenOperation;
import org.eclipse.swt.graphics.Point;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.ISources;
import org.eclipse.ui.handlers.HandlerUtil;

import at.laplace.tmpxplugin.scanner.ReuseTokenFactory;
import at.laplace.tmpxplugin.scanner.StringScanner;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.scanner.Token;
import at.laplace.tmpxplugin.scanner.TokenType;
import at.laplace.tmpxplugin.ui.editor.ASMEditor;

public class RenameSymbolHandler extends AbstractHandler {
    final StringScanner scanner;
    final ReuseTokenFactory tokenFactory;
    final TmpScanner<Token> tokenizer;
    
    public RenameSymbolHandler() {
        super();
        scanner = new StringScanner();
        tokenFactory = new ReuseTokenFactory();
        tokenizer = new TmpScanner<Token>(tokenFactory);
    }

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        IEditorPart activeEditor = HandlerUtil.getActiveEditor(event);
        if (!(activeEditor instanceof ASMEditor editor)) {
            return null;
        }

        String symbol = getSelectedSymbol(editor);
        if (symbol == null || symbol.isBlank()) {
            return null;
        }

        if (editor.getEditorInput() instanceof IFileEditorInput fileInput) {
            IProject project = fileInput.getFile().getProject();
            RenameSymbolRefactoring refactoring = new RenameSymbolRefactoring(
                    project, symbol);
            RenameSymbolWizard wizard = new RenameSymbolWizard(refactoring);
            try {
                new RefactoringWizardOpenOperation(wizard).run(
                        HandlerUtil.getActiveShell(event), "Rename Symbol");
            } catch (InterruptedException ignored) {
            }
        }
        return null;
    }

    @Override
    public void setEnabled(Object evaluationContext) {
        Object editor = HandlerUtil.getVariable(evaluationContext,
                ISources.ACTIVE_EDITOR_NAME);
        if (editor instanceof ASMEditor asmEditor) {
            String symbol = getSelectedSymbol(asmEditor);
            setBaseEnabled(symbol != null && !symbol.isBlank());
        } else {
            setBaseEnabled(false);
        }
    }
    
    private String getSelectedSymbol(ASMEditor editor) {
        var viewer = editor.getAdapter(ISourceViewer.class);
        if (viewer == null) {
            return null;
        }
        IDocument doc = viewer.getDocument();
        Point sel = viewer.getSelectedRange();
        
        try {
            var lineInfo = doc.getLineInformationOfOffset(sel.x);
            var line = doc.get(lineInfo.getOffset(), lineInfo.getLength());
            var tokenOffset = sel.x - lineInfo.getOffset();
            scanner.setLine(line);
            return symbolAt(tokenOffset);
        } catch (BadLocationException e) {
            return null;
        }
    }
    
    private String symbolAt(int tokenOffset) {
        var t = nextToken();
        while (t.type != TokenType.EOS  && t.type != TokenType.EOL) {
            var column = tokenizer.getTokenColumn();
            if (column <= tokenOffset && tokenOffset < column + t.text.length()) {
                if (t.type == TokenType.LABEL) {
                    return t.text;
                } else if (t.type == TokenType.MACRO_CALL) {
                    return t.text.substring(1);
                } else {
                    return null;
                }
            }
            t = nextToken();
        }
        return null;
    }
    

    private Token nextToken() {
        return tokenizer.evaluate(scanner);
    }

}
