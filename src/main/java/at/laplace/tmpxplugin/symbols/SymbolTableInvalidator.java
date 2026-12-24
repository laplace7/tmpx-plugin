package at.laplace.tmpxplugin.symbols;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.IResourceDeltaVisitor;
import org.eclipse.core.runtime.CoreException;

public class SymbolTableInvalidator implements IResourceChangeListener, IResourceDeltaVisitor {

    @Override
    public void resourceChanged(IResourceChangeEvent event) {
        try {
            if (event.getType() == IResourceChangeEvent.PRE_CLOSE && event.getResource() != null) {
                var resource = event.getResource();
                if (resource.getType() == IResource.PROJECT) {
                    SymbolTable.getInstance().removeProject((IProject)resource);
                    DebugSymbols.removeSymbols((IProject)resource);
                }
            }
            var delta = event.getDelta();
            if (delta != null) {
                delta.accept(this);
            }
        } catch (CoreException e) {
        }
    }

    @Override
    public boolean visit(IResourceDelta delta) throws CoreException {
        if (delta.getKind() == IResourceDelta.REMOVED) {
            var resource = delta.getResource();
            if (resource.getType() == IResource.FILE) {
                SymbolTable.getInstance().removeFile((IFile) resource);
            } else if (resource.getType() == IResource.PROJECT) {
                var project = (IProject) resource;
                SymbolTable.getInstance().removeProject(project);
                DebugSymbols.removeSymbols((IProject)resource);                
            }
        }
        return true;
    }

}
