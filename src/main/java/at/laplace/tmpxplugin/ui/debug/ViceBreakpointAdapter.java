package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.model.IBreakpoint;
import org.eclipse.debug.core.model.ILineBreakpoint;
import org.eclipse.debug.ui.actions.IToggleBreakpointsTarget;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.texteditor.ITextEditor;

import at.laplace.tmpxplugin.Constants;

public class ViceBreakpointAdapter implements IToggleBreakpointsTarget {

    @Override
    public void toggleLineBreakpoints(IWorkbenchPart part, ISelection selection)
            throws CoreException {
        if (!(part instanceof ITextEditor editor)
                || !(selection instanceof ITextSelection textSelection)) {
            return;
        }

        IResource resource = editor.getEditorInput()
                .getAdapter(IResource.class);
        if (resource == null) {
            return;
        }

        // Eclipse TextSelection ist 0-basiert, Marker sind 1-basiert
        int lineNumber = textSelection.getStartLine() + 1; 

        // Prüfen, ob in dieser Zeile bereits ein Breakpoint existiert -> dann
        // löschen
        IBreakpoint[] breakpoints = DebugPlugin.getDefault()
                .getBreakpointManager()
                .getBreakpoints(Constants.DEBUG_MODEL_ID);
        for (IBreakpoint bp : breakpoints) {
            if (resource.equals(bp.getMarker().getResource())
                    && bp instanceof ILineBreakpoint lineBp) {
                if (lineBp.getLineNumber() == lineNumber) {
                    bp.delete();
                    return;
                }
            }
        }

        // Sonst neuen Breakpoint anlegen
        ViceLineBreakpoint lineBreakpoint = new ViceLineBreakpoint(resource,
                lineNumber);
        DebugPlugin.getDefault().getBreakpointManager()
                .addBreakpoint(lineBreakpoint);
    }

    @Override
    public boolean canToggleLineBreakpoints(IWorkbenchPart part,
            ISelection selection) {
        return part instanceof ITextEditor;
    }

    @Override
    public void toggleMethodBreakpoints(IWorkbenchPart part,
            ISelection selection) {
    }

    @Override
    public boolean canToggleMethodBreakpoints(IWorkbenchPart part,
            ISelection selection) {
        return false;
    }

    @Override
    public void toggleWatchpoints(IWorkbenchPart part, ISelection selection) {
    }

    @Override
    public boolean canToggleWatchpoints(IWorkbenchPart part,
            ISelection selection) {
        return false;
    }
}