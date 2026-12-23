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
                var dialog = new ElementTreeSelectionDialog(parent.getShell(),
                        new WorkbenchLabelProvider(),
                        new WorkbenchContentProvider());

                dialog.setTitle(title);
                dialog.setMessage(message);
                dialog.setInput(ResourcesPlugin.getWorkspace().getRoot());
                var path = Path.fromPortableString(text.getText());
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

                if (dialog.open() == Window.OK) {
                    var resource = (IResource) dialog.getFirstResult();
                    var value = resource != null
                            ? resource.getFullPath().toPortableString()
                            : "";
                    text.setText(value);
                }
            }
        });
        return text;
    }

    public static interface IResourceFilter {
        boolean viewerFilter(Object parentElement, Object element);

        boolean resourceFilter(Object resource);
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
}
