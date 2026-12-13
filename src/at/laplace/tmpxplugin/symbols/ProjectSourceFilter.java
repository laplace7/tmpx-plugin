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
        var cwd = ProjectPropertyHelper.getCwd(store);
        // project relative path
        prefix = IPath.fromOSString(cwd);
    }
    
    @Override
    public boolean test(IPath path) {
        return prefix.isPrefixOf(path);
    }

}
