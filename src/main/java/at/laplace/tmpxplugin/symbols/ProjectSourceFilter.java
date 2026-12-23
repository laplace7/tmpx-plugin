package at.laplace.tmpxplugin.symbols;

import java.util.function.Predicate;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IPath;

import at.laplace.tmpxplugin.ui.properties.ProjectPropertyHelper;

public class ProjectSourceFilter implements Predicate<IPath> {

    private final IPath prefix;
    
    public static Predicate<IPath> of(IProject project) {
        return new ProjectSourceFilter(project);
    }
    
    public ProjectSourceFilter(IProject project) {
        var store = ProjectPropertyHelper.getStore(project);
        var sourceDir = ProjectPropertyHelper.getSourceFolder(project, store);
        // project relative path
        prefix = sourceDir != null ? sourceDir.getFullPath() : null;
    }
    
    @Override
    public boolean test(IPath path) {
        return prefix != null && prefix.isPrefixOf(path);
    }

}
