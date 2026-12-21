package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.model.IPersistableSourceLocator;
import org.eclipse.debug.core.model.IStackFrame;

public class ViceSourceLocator implements IPersistableSourceLocator {

    @Override
    public Object getSourceElement(IStackFrame stackFrame) {
        if (stackFrame instanceof ViceStackFrame viceFrame
                && viceFrame.getSourceLocation() != null) {
            return viceFrame.getSourceLocation().file();
        }
        return null;
    }

    @Override
    public String getMemento() throws CoreException {
        return "";
    }

    @Override
    public void initializeFromMemento(String memento) throws CoreException {
    }

    @Override
    public void initializeDefaults(ILaunchConfiguration configuration)
            throws CoreException {
    }
}
