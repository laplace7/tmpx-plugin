package at.laplace.tmpxplugin.ui.properties;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;
import org.eclipse.jface.preference.StringButtonFieldEditor;
import org.eclipse.swt.widgets.Composite;

import at.laplace.tmpxplugin.ui.ResourceChooser;
import at.laplace.tmpxplugin.ui.ResourceChooser.IResourceFilter;

public class ResourceFieldEditor extends StringButtonFieldEditor {

    private final IProject project;
    private String chooserTitle;
    private String chooserMessage;
    IResourceFilter filter;
    
    ResourceFieldEditor(String name, String labelText, IProject project, Composite parent) {
        super(name, labelText, parent);
        this.project = project;
    }

    public void setChooser(String title, String message) {
        this.chooserTitle = title;
        this.chooserMessage = message;
    }
    
    public void setFilter(IResourceFilter filter) {
        this.filter = filter;
    }
    
    @Override
    protected String changePressed() {
        var value = getTextControl().getText();
        String workspacePath = "";
        var member = project.findMember(value);
        if (member != null) {
            workspacePath = member.getFullPath().toPortableString();
        }
        
        var newValue = ResourceChooser.open(getShell(), chooserTitle, chooserMessage, workspacePath, filter);
        
        if (newValue == null) {
            return null;
        }
        var path = Path.fromPortableString(newValue);
        var newMember = ResourcesPlugin.getWorkspace().getRoot().findMember(path);
        if (newMember == null) {
            return null;
        }
        var projectPath = newMember.getProjectRelativePath().toPortableString();
        return projectPath;
    }

}
