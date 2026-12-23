package at.laplace.tmpxplugin.ui.launch;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Status;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchConfigurationWorkingCopy;

public class LaunchConfigUtils {
    
    public static IFolder getFolder(ILaunchConfiguration configuration, String key) throws CoreException {
        String workingDir = configuration.getAttribute(key, "");
        if (workingDir == null || (workingDir = workingDir.trim()).isEmpty()) {
            throw new CoreException(Status.error("Folder not configured!"));
        }
        
        var path = IPath.fromPortableString(workingDir);
        var resource = ResourcesPlugin.getWorkspace().getRoot().findMember(path);
        if (!(resource instanceof IFolder folder)) {
            throw new CoreException(Status.error("Folder not found!"));
        }
        if (!folder.isAccessible()) {
            throw new CoreException(Status.error("Folder is not accessible!"));
        }
        return folder;
    }
    
    public static IFile getFile(ILaunchConfiguration configuration, String key) throws CoreException {
        String value = configuration.getAttribute(key, "");
        if (value == null || (value = value.trim()).isEmpty()) {
            throw new CoreException(Status.error("File not configured!"));
        }
        
        var path = IPath.fromPortableString(value);
        var resource = ResourcesPlugin.getWorkspace().getRoot().findMember(path);
        if (!(resource instanceof IFile file)) {
            throw new CoreException(Status.error("File not found!"));
        }
        if (!file.isAccessible()) {
            throw new CoreException(Status.error("File is not accessible!"));            
        }
        return file;
    }
    
    public static void setResource(ILaunchConfigurationWorkingCopy copy, String key, IResource resource) {
        var path = resource.getFullPath().toPortableString();
        copy.setAttribute(key, path.toString());
    }
    
    public static boolean equalsResource(ILaunchConfiguration configuration, String key, IResource resource) throws CoreException {
        var path = resource.getFullPath().toPortableString();
        return configuration.getAttribute(key, "").equalsIgnoreCase(path.toString());
    }
}
