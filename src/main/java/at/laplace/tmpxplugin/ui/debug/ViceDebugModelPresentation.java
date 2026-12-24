package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.core.resources.IFile;
import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.model.IDebugTarget;
import org.eclipse.debug.core.model.IStackFrame;
import org.eclipse.debug.core.model.IThread;
import org.eclipse.debug.core.model.IValue;
import org.eclipse.debug.ui.IDebugModelPresentation;
import org.eclipse.debug.ui.IValueDetailListener;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.part.FileEditorInput;

import at.laplace.tmpxplugin.Constants;

public class ViceDebugModelPresentation extends LabelProvider
        implements IDebugModelPresentation {

    @Override
    public IEditorInput getEditorInput(Object element) {
        if (element instanceof IFile file) {
            return new FileEditorInput(file);
        }
        return null;
    }

    @Override
    public String getEditorId(IEditorInput input, Object element) {
        if (element instanceof IFile) {
            return Constants.EDITOR_ID;
        }
        return null;
    }

    @Override
    public void setAttribute(String attribute, Object value) {
    }

    @Override
    public void computeDetail(IValue value, IValueDetailListener listener) {
        try {
            listener.detailComputed(value, value.getValueString());
        } catch (Exception ignored) {
        }
    }
    
    @Override
    public String getText(Object element) {
        try {
            if (element instanceof IDebugTarget target) {
                return target.getName();
            }
            if (element instanceof IThread thread) {
                return thread.getName();
            }
            if (element instanceof IStackFrame frame) {
                return frame.getName();
            }
        } catch (DebugException e) {
            return e.getMessage();
        }
        return super.getText(element);
    }
}
