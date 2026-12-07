package at.laplace.tmpxplugin.ui.properties;


import java.io.File;
import java.io.IOException;

import org.eclipse.core.resources.IProject;
import org.eclipse.jface.preference.DirectoryFieldEditor;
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

public class BuildPropertyPage extends PropertyPage {

    private static final String[] COMPILER_EXTENSIONS = { "*", "*.bat", "*.cmd", "*.exe", "*.ps1", "*.sh"  };
    
	private ScopedPreferenceStore store;

	private FileFieldEditor compiler;
    private DirectoryFieldEditor workingDirectory;
    private StringFieldEditor inputFile;
    private DirectoryFieldEditor buildPath;
    private StringFieldEditor outputFile;
    private StringFieldEditor listFile;
    private StringFieldEditor options;
	
	@Override
	protected Control createContents(Composite parent) {
		final IProject project = (IProject) super.getElement();

		final String projectPath = project.getLocation().toOSString();

		store = ProjectPropertyHelper.getStore(project);
    	compiler = createProjectRelativeFile(Constants.PROJECT_PREFS_COMPILER_KEY, Messages.COMPILER_NAME, parent, projectPath, COMPILER_EXTENSIONS);
        createLabel(Messages.COMPILER_DESCRIPTION, parent);
        
    	workingDirectory = createProjectRelateiveDirectory(Constants.PROJECT_PREFS_CWD_KEY, Messages.COMPILER_CWD, parent, projectPath);
        createLabel(Messages.COMPILER_CWD_DESCRIPTION, parent);
        
    	inputFile = createStringField(Constants.PROJECT_PREFS_INPUT_KEY, Messages.COMPILER_INPUT, parent);
        createLabel(Messages.COMPILER_INPUT_DESCRIPTION, parent);
        
    	buildPath = createProjectRelateiveDirectory(Constants.PROJECT_PREFS_BUILD_DIRECTORY_KEY, Messages.COMPILER_BUILD_DIR, parent, projectPath);
        createLabel(Messages.COMPILER_BUILD_DIR_DESCRIPTION, parent);
        
        outputFile = createStringField(Constants.PROJECT_PREFS_OUTPUT_KEY, Messages.COMPILER_OUTPUT, parent);
        
        listFile = createStringField(Constants.PROJECT_PREFS_LIST_FILE_KEY, Messages.COMPILER_LIST_FILE, parent);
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
    
    private DirectoryFieldEditor createProjectRelateiveDirectory(String prefsKey, String label, Composite parent, String projectPath) {
        var container = createContainer(parent);

        var directory = new DirectoryFieldEditor(prefsKey, label, container) {
            
            @Override
            public void setStringValue(String value) {
                value = tryMakeRelative(projectPath, value);
                super.setStringValue(value);
            }
            
        };

        directory.setFilterPath(new File(projectPath));
        directory.setPreferenceStore(store);
        directory.load();
        return directory;
    }
    
    private FileFieldEditor createProjectRelativeFile(String prefsKey, String label, Composite parent, String projectPath, String[] extensions) {
        var container = createContainer(parent);
        
        var file = new FileFieldEditor(prefsKey, label, true, container) {
            @Override
            public void setStringValue(
                    String value) {
                value = tryMakeRelative(projectPath, value);
                super.setStringValue(value);
            }
            
        };
        
        file.setEmptyStringAllowed(true);
        file.setFileExtensions(extensions);
        file.setFilterPath(new File(projectPath));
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
	    workingDirectory.store();
	    inputFile.store();
	    buildPath.store();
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
