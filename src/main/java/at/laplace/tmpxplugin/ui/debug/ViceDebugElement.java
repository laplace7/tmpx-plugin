package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.PlatformObject;
import org.eclipse.debug.core.DebugEvent;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.model.IDebugElement;
import org.eclipse.debug.core.model.IDebugTarget;

import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.symbols.DebugSymbols;
import at.laplace.tmpxplugin.symbols.DebugSymbols.DebugSymbol;

public abstract class ViceDebugElement extends PlatformObject
        implements IDebugElement {

    protected final ViceDebugTarget target;

    public ViceDebugElement(ViceDebugTarget target) {
        this.target = target;
    }

    @Override
    public String getModelIdentifier() {
        return Constants.DEBUG_MODEL_ID;
    }

    @Override
    public IDebugTarget getDebugTarget() {
        return target;
    }

    @Override
    public ILaunch getLaunch() {
        return target.getLaunch();
    }
    
    protected void fireChangeEvent(int detail) {
        fireEvent(new DebugEvent(this, DebugEvent.CHANGE, detail));
    }
    
    protected void fireCreationEvent() {
        fireEvent(new DebugEvent(this, DebugEvent.CREATE));
    }

    protected void fireResumeEvent(int detail) {
        fireEvent(new DebugEvent(this, DebugEvent.RESUME, detail));
    }

    protected void fireSuspendEvent(int detail) {
        fireEvent(new DebugEvent(this, DebugEvent.SUSPEND, detail));
    }

    protected void fireTerminateEvent() {
        fireEvent(new DebugEvent(this, DebugEvent.TERMINATE));
    }

    private void fireEvent(DebugEvent event) {
        DebugPlugin manager = DebugPlugin.getDefault();
        if (manager != null) {
            manager.fireDebugEventSet(new DebugEvent[] { event });
        }
    }
    
    public IProject getProject() {
        return target.getProject();
    }
    
    public DebugSymbol findSymbol(String expression) {
        var project = getProject();
        if (project != null) {
            return DebugSymbols.findSymbol(project, expression);
        }
        return null;
    }
}
