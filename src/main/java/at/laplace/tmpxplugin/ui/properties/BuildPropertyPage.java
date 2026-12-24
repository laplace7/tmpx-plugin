package at.laplace.tmpxplugin.ui.properties;


import java.io.File;
import java.io.IOException;

import org.eclipse.core.resources.IProject;
import org.eclipse.jface.preference.FileFieldEditor;
import org.eclipse.jface.preference.StringFieldEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.dialogs.PropertyPage;
import org.eclipse.ui.preferences.ScopedPreferenceStore;

import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Messages;
import at.laplace.tmpxplugin.ui.ResourceChooser.IResourceFilter;

public class BuildPropertyPage extends PropertyPage {

    private static final String[] COMPILER_EXTENSIONS = { "*", "*.bat", "*.cmd", "*.exe", "*.ps1", "*.sh"  };
    
	private ScopedPreferenceStore store;

	private FileFieldEditor compiler;
    private ResourceFieldEditor sourceDir;
    private ResourceFieldEditor inputFile;
    private ResourceFieldEditor buildDir;
    private ResourceFieldEditor outputFile;
    private ResourceFieldEditor listFile;
    private StringFieldEditor options;
	
	@Override
	protected Control createContents(Composite parent) {
		final IProject project = (IProject) super.getElement();

		store = ProjectPropertyHelper.getStore(project);
    	compiler = createFileEditor(Constants.PROJECT_PREFS_COMPILER_KEY, Messages.COMPILER_NAME, parent, COMPILER_EXTENSIONS);
        createLabel(Messages.COMPILER_DESCRIPTION, parent);
        
    	sourceDir = createWorkspaceFolderEditor(Constants.PROJECT_PREFS_SOURCE_DIR_KEY, Messages.COMPILER_SOURCE_DIR, project, parent);
        createLabel(Messages.COMPILER_SOURCE_DIR_DESCRIPTION, parent);
        
    	inputFile = createWorkspaceFileEditor(Constants.PROJECT_PREFS_INPUT_KEY, Messages.COMPILER_INPUT, project, parent);
        createLabel(Messages.COMPILER_INPUT_DESCRIPTION, parent);
        
    	buildDir = createWorkspaceFileEditor(Constants.PROJECT_PREFS_BUILD_DIRECTORY_KEY, Messages.COMPILER_BUILD_DIR, project, parent);
        createLabel(Messages.COMPILER_BUILD_DIR_DESCRIPTION, parent);
        
        outputFile = createWorkspaceFileEditor(Constants.PROJECT_PREFS_OUTPUT_KEY, Messages.COMPILER_OUTPUT, project, parent);
        
        listFile = createWorkspaceFileEditor(Constants.PROJECT_PREFS_LIST_FILE_KEY, Messages.COMPILER_LIST_FILE, project, parent);
        createLabel(Messages.COMPILER_LIST_FILE_DESCRIPTION, parent);
        
    	options = createStringField(Constants.PROJECT_PREFS_OPTIONS_KEY, Messages.COMPILER_OPTIONS, parent);

		return parent;
	}
	
	private void createLabel(String text, Composite parent) {
        var label = new Label(parent, SWT.LEFT);
        var gridData = new GridData();
        gridData.horizontalSpan = 3;
        label.setLayoutData(gridData);
        label.setText(text);	    
	}

	private Composite createContainer(Composite parent) {
        var container = new Composite(parent, SWT.FILL);
        
        GridData gridData = new GridData();
        gridData.horizontalAlignment = GridData.FILL;
        gridData.grabExcessHorizontalSpace = true;
        container.setLayoutData(gridData);

        return container;
	}
	
    private FileFieldEditor createFileEditor(String prefsKey, String label, Composite parent, String[] extensions) {
        var container = createContainer(parent);
        
        var file = new FileFieldEditor(prefsKey, label, true, container);
        
        file.setEmptyStringAllowed(true);
        file.setFileExtensions(extensions);
        file.setPreferenceStore(store);
        file.load();     
        return file;
    }

    private ResourceFieldEditor createWorkspaceFolderEditor(String prefsKey, String label, IProject project, Composite parent) {
        var container = createContainer(parent);

        var directory = new ResourceFieldEditor(prefsKey, label, project, container);
        
        directory.setChooser(Messages.LAUNCH_SELECT_FOLDER, Messages.LAUNCH_SELECT_FOLDER_DESC);
        directory.setFilter(IResourceFilter.projectFolder(project));
        directory.setPreferenceStore(store);
        directory.load();
        return directory;
    }
    
    private ResourceFieldEditor createWorkspaceFileEditor(String prefsKey, String label, IProject project, Composite parent) {
        var container = createContainer(parent);
        
        var file = new ResourceFieldEditor(prefsKey, label, project, container);
        
        file.setChooser(Messages.LAUNCH_SELECT_FILE, Messages.LAUNCH_SELECT_FILE_DESC);
        file.setFilter(IResourceFilter.projectFile(project));
        file.setEmptyStringAllowed(true);
        file.setPreferenceStore(store);
        file.load();     
        return file;
    }
    
    private StringFieldEditor createStringField(String prefsKey, String label, Composite parent) {
        var container = createContainer(parent);
        
        var field = new StringFieldEditor(prefsKey, label, container);
        field.setEmptyStringAllowed(true);
        field.setPreferenceStore(store);
        field.load();
        return field;
    }
    
    static String tryMakeRelative(String root, String path) {
        if (path == null) {
            return null;
        }
        
        if (path.startsWith(root)){
            path = path.substring(root.length());
            if (path.startsWith(File.separator)){
                path = path.substring(File.separator.length());
            }
        } 
        return path;
    }

	@Override
	protected void performApply() {
		doStore();
		super.performApply();
	}

	private void doStore() {
	    
        compiler.store();
	    sourceDir.store();
	    inputFile.store();
	    buildDir.store();
	    outputFile.store();
	    listFile.store();
	    options.store();
	    
		try {
			store.save();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	@Override
	public boolean performOk() {
		doStore();
		return super.performOk();
	}

}
