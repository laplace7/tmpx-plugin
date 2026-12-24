package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.core.sourcelookup.AbstractSourceLookupDirector;
import org.eclipse.debug.core.sourcelookup.AbstractSourceLookupParticipant;
import org.eclipse.debug.core.sourcelookup.ISourceLookupParticipant;

public class ViceSourceLookupDirector extends AbstractSourceLookupDirector {

    @Override
    public void initializeParticipants() {
        addParticipants(new ISourceLookupParticipant[] {
                new AbstractSourceLookupParticipant() {
                    @Override
                    public String getSourceName(Object object)
                            throws CoreException {
                        if (object instanceof ViceStackFrame frame
                                && frame.getSourceLocation() != null) {
                            return frame.getSourceLocation().file().getName();
                        }
                        return null;
                    }

                    @Override
                    public Object[] findSourceElements(Object object)
                            throws CoreException {
                        if (object instanceof ViceStackFrame frame
                                && frame.getSourceLocation() != null) {
                            return new Object[] {
                                    frame.getSourceLocation().file() };
                        }
                        return new Object[0];
                    }
                } });
    }
}
