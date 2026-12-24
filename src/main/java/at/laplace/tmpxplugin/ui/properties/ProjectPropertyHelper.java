package at.laplace.tmpxplugin.ui.properties;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ProjectScope;
import org.eclipse.core.runtime.IPath;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.ui.preferences.ScopedPreferenceStore;

import at.laplace.tmpxplugin.Constants;

public class ProjectPropertyHelper {

	public static ScopedPreferenceStore getStore(IProject project){
		
		ProjectScope projectScope = new ProjectScope(project); 
				
		ScopedPreferenceStore store = new ScopedPreferenceStore(projectScope, Constants.PLUGIN_ID);
        store.setDefault(Constants.PROJECT_PREFS_SOURCE_DIR_KEY, "src");
        store.setDefault(Constants.PROJECT_PREFS_INPUT_KEY, "src/main.asm");
        store.setDefault(Constants.PROJECT_PREFS_BUILD_DIRECTORY_KEY, "build");
        store.setDefault(Constants.PROJECT_PREFS_OUTPUT_KEY, "build/program.prg");
        store.setDefault(Constants.PROJECT_PREFS_LIST_FILE_KEY, "build/program.lst");
        store.setDefault(Constants.PROJECT_PREFS_OPTIONS_KEY, "");
		return store;
	}
	
	public static String getCompiler(IPreferenceStore store) {
	    return store.getString(Constants.PROJECT_PREFS_COMPILER_KEY);
	}

	public static IFolder getSourceFolder(IProject project, IPreferenceStore store) {
        return getFolder(project, store, Constants.PROJECT_PREFS_SOURCE_DIR_KEY);
    }
	
    public static IPath getSourcePath(IProject project, IPreferenceStore store) {
        return getPath(project, store, Constants.PROJECT_PREFS_SOURCE_DIR_KEY);
    }
	
    public static IFile getInputFile(IProject project, IPreferenceStore store) {
        return getFile(project, store, Constants.PROJECT_PREFS_INPUT_KEY);
    }

    public static IPath getInputPath(IProject project, IPreferenceStore store) {
        return getPath(project, store, Constants.PROJECT_PREFS_INPUT_KEY);
    }
    
    public static IFolder getBuildFolder(IProject project, IPreferenceStore store) {
        return getFolder(project, store, Constants.PROJECT_PREFS_BUILD_DIRECTORY_KEY);
    }

    public static IPath getBuildPath(IProject project, IPreferenceStore store) {
        return getPath(project, store, Constants.PROJECT_PREFS_BUILD_DIRECTORY_KEY);
    }

    public static IFile getOutputFile(IProject project, IPreferenceStore store) {
        return getFile(project, store, Constants.PROJECT_PREFS_OUTPUT_KEY);
    }

    public static IPath getOutputPath(IProject project, IPreferenceStore store) {
        return getPath(project, store, Constants.PROJECT_PREFS_OUTPUT_KEY);
    }

    public static IFile getListFile(IProject project, IPreferenceStore store) {
        return getFile(project, store, Constants.PROJECT_PREFS_LIST_FILE_KEY);
    }

    public static IPath getListPath(IProject project, IPreferenceStore store) {
        return getPath(project, store, Constants.PROJECT_PREFS_LIST_FILE_KEY);
    }
    
    public static String getOptions(IPreferenceStore store) {
        return store.getString(Constants.PROJECT_PREFS_OPTIONS_KEY);
    }
    
    public static IFile getFile(IProject project, IPreferenceStore store, String key) {
        var resource = getResource(project, store, key);
        if (resource instanceof IFile file) {
            return file;
        }
        return null;
    }
    
    public static IFolder getFolder(IProject project, IPreferenceStore store, String key) {
        var resource = getResource(project, store, key);
        if (resource instanceof IFolder file) {
            return file;
        }
        return null;
    }
    
    public static IResource getResource(IProject project, IPreferenceStore store, String key) {
        var path = store.getString(key);
        if (path == null) {
            return null;
        }
        return project.findMember(path);
    }
    
    public static IPath getPath(IProject project, IPreferenceStore store, String key) {
        var path = store.getString(key);
        if (path == null) {
            return null;
        }
        return project.getLocation().append(path);
    }
    
}
