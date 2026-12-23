package at.laplace.tmpxplugin.ui;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.dialogs.ElementTreeSelectionDialog;
import org.eclipse.ui.dialogs.ISelectionStatusValidator;
import org.eclipse.ui.model.WorkbenchContentProvider;
import org.eclipse.ui.model.WorkbenchLabelProvider;
import org.eclipse.ui.views.navigator.ResourceComparator;

import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Messages;

public class ResourceChooser {

    private static IResourceFilter FILE_FILTER = new FileFilter();
    private static IResourceFilter FOLDER_FILTER = new FolderFilter();

    public static Text forFile(String labelText, String title, String message,
            Composite parent) {
        return create(labelText, title, message, FILE_FILTER, parent);
    }

    public static Text forFolder(String labelText, String title, String message,
            Composite parent) {
        return create(labelText, title, message, FOLDER_FILTER, parent);
    }

    public static Text create(String labelText, String title, String message,
            IResourceFilter filter, Composite parent) {
        Label label = new Label(parent, SWT.NONE);
        label.setText(labelText);

        Text text = new Text(parent, SWT.SINGLE | SWT.BORDER);
        text.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));

        Button button = new Button(parent, SWT.PUSH);
        button.setText(Messages.BROWSE);
        button.addListener(SWT.Selection, new Listener() {
            public void handleEvent(Event event) {
                var newText = open(parent.getShell(), title, message, text.getText(), filter);
                if (newText != null) {
                    text.setText(newText);
                }
            }
        });
        return text;
    }
    
    public static String open(Shell shell, String title, String message, String current, IResourceFilter filter) {
        var dialog = new ElementTreeSelectionDialog(shell,
                new WorkbenchLabelProvider(),
                new WorkbenchContentProvider());

        dialog.setTitle(title);
        dialog.setMessage(message);
        dialog.setInput(ResourcesPlugin.getWorkspace().getRoot());
        var path = Path.fromPortableString(current);
        var member = ResourcesPlugin.getWorkspace().getRoot()
                .findMember(path);
        if (member != null) {
            dialog.setInitialSelection(member);
        }
        dialog.setComparator(
                new ResourceComparator(ResourceComparator.NAME));
        dialog.setAllowMultiple(false);
        dialog.setValidator(new ISelectionStatusValidator() {
            public IStatus validate(Object[] selection) {
                if ((selection != null) && (selection.length != 0)
                        && filter.resourceFilter(selection[0])) {
                    return new Status(IStatus.OK, Constants.PLUGIN_ID,
                            IStatus.OK, "", null);
                }

                return new Status(IStatus.ERROR, Constants.PLUGIN_ID,
                        IStatus.ERROR, "", null);
            }
        });
        dialog.addFilter(new ViewerFilter() {

            @Override
            public boolean select(Viewer viewer, Object parentElement,
                    Object element) {
                return filter.viewerFilter(parentElement, element);
            }
        });

        String result = null;
        if (dialog.open() == Window.OK) {
            var resource = (IResource) dialog.getFirstResult();
            result = resource != null ? resource.getFullPath().toPortableString() : "";
        }
        return result;
    }

    public static interface IResourceFilter {
        boolean viewerFilter(Object parentElement, Object element);

        boolean resourceFilter(Object resource);
        
        public static IResourceFilter folder() {
            return FOLDER_FILTER;
        }
        
        public static IResourceFilter file() {
            return FILE_FILTER;
        }
        
        public static IResourceFilter projectFile(IProject project) {
            return new ProjectFileFilter(project);
        }
        
        public static IResourceFilter projectFolder(IProject project) {
            return new ProjectFolderFilter(project);
        }
    }

    static class FileFilter implements IResourceFilter {

        @Override
        public boolean viewerFilter(Object parentElement, Object element) {
            return true;
        }

        @Override
        public boolean resourceFilter(Object resource) {
            return resource instanceof IFile;
        }

    }

    static class FolderFilter implements IResourceFilter {

        @Override
        public boolean viewerFilter(Object parentElement, Object element) {
            return element instanceof IFolder || element instanceof IProject;
        }

        @Override
        public boolean resourceFilter(Object resource) {
            return resource instanceof IFolder;
        }

    }
    

    static class ProjectFileFilter implements IResourceFilter {
        
        private final IProject project;
        
        ProjectFileFilter(IProject project) {
            this.project = project;
        }

        @Override
        public boolean viewerFilter(Object parentElement, Object element) {
            if (element instanceof IProject project) {
                return this.project.equals(project);
            }
            return true;
        }

        @Override
        public boolean resourceFilter(Object resource) {
            return resource instanceof IFile;
        }

    }

    static class ProjectFolderFilter implements IResourceFilter {

        private final IProject project;
        
        ProjectFolderFilter(IProject project) {
            this.project = project;
        }

        @Override
        public boolean viewerFilter(Object parentElement, Object element) {
            if (element instanceof IFolder) {
                return true;
            }
            if (element instanceof IProject project) {
                return this.project.equals(project);
            }
            return false;
        }

        @Override
        public boolean resourceFilter(Object resource) {
            return resource instanceof IFolder;
        }

    }

}
