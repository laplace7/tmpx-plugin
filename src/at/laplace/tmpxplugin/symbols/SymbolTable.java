package at.laplace.tmpxplugin.symbols;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceProxy;
import org.eclipse.core.resources.IResourceProxyVisitor;
import org.eclipse.core.runtime.CoreException;

import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Patterns;

public class SymbolTable {

    public static SymbolLocation find(IProject project, SymbolKind[] kinds, String name) {
        var resolver = new SymbolResolver(name);
        SymbolTable.lookup(project, kinds, resolver);
        return resolver.getFoundSymbol();
    }
    
    public static void lookup(IProject project, SymbolKind[] kinds, SymbolTableListener listener) {

        final List<IFile> files = new ArrayList<>();

        try {
            var nature = project.getNature(Constants.NATURE_ID);
            if (nature == null) {
                return;
            }

            project.accept(new IResourceProxyVisitor() {

                @Override
                public boolean visit(IResourceProxy proxy)
                        throws CoreException {
                    if (proxy.getType() == IResource.FILE) {
                        IResource resource = proxy.requestResource();
                        resource.getFileExtension();
                        if (resource instanceof IFile file) {
                            var extension = resource.getFileExtension();
                            if (extension != null
                                    && Patterns.EXTENSION_PATTERN_ALL
                                            .matcher(extension).matches()) {
                                files.add(file);
                            }
                        }
                        return false;
                    }
                    return true;
                }
            }, IResource.NONE);
        } catch (CoreException e) {
        }

        done:
        for (var file : files) {
            try {
                for (var kind : kinds) {
                    @SuppressWarnings({ "unchecked" })
                    var symbolLocations = (List<SymbolLocation>) file
                            .getSessionProperty(kind.getSessionKey());
                    if (symbolLocations != null) {
                        if (!listener.entry(file, kind, symbolLocations)) {
                            break done;
                        }
                    }
                }
            } catch (CoreException e) {
                // ignored
            }

        }
    }
}
