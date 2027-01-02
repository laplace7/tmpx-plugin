package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.core.model.IBreakpoint;
import org.eclipse.debug.core.model.LineBreakpoint;

import at.laplace.tmpxplugin.Constants;

public class ViceLineBreakpoint extends LineBreakpoint {

    public ViceLineBreakpoint() {
    }

    @SuppressWarnings("unused")
    public ViceLineBreakpoint(IResource resource, int lineNumber) throws CoreException {
        run(getMarkerRule(resource), monitor -> {
            IMarker marker = resource.createMarker(Constants.LINE_BREAKPOINT_MARKER_ID);
            setMarker(marker);
            marker.setAttribute(IBreakpoint.ENABLED, Boolean.TRUE);
            marker.setAttribute(IMarker.LINE_NUMBER, lineNumber);
            marker.setAttribute(IBreakpoint.ID, getModelIdentifier());
            marker.setAttribute(IMarker.MESSAGE, "ASM Breakpoint: " + resource.getName() + " [line: " + lineNumber + "]");
            setBreakpointLabel("%s [line: %d]".formatted(resource.getName(), lineNumber));
        });
    }

    @Override
    public String getModelIdentifier() {
        return Constants.DEBUG_MODEL_ID;
    }
    
    @Override
    public String toString() {
        return getBreakpointLabel();
    }
}

