package at.laplace.tmpxplugin.ui.perspectives;

import org.eclipse.ui.IFolderLayout;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;
import org.eclipse.ui.console.IConsoleConstants;

import at.laplace.tmpxplugin.Constants;

public class TmpPerspective implements IPerspectiveFactory {

    private IPageLayout factory;

    public TmpPerspective() {
        super();
    }

    public void createInitialLayout(IPageLayout factory) {
        this.factory = factory;
        addViews();
        addActionSets();
        addNewWizardShortcuts();
        addPerspectiveShortcuts();
        addViewShortcuts();
    }

    private void addViews() {
        // Creates the overall folder layout.
        // Note that each new Folder uses a percentage of the remaining
        // EditorArea.
        IFolderLayout topLeft = factory.createFolder("topLeft", // NON-NLS-1
                IPageLayout.LEFT, 0.25f, factory.getEditorArea());
        topLeft.addView(IPageLayout.ID_PROJECT_EXPLORER);
        topLeft.addPlaceholder(Constants.NAVIGATOR_ID);

        IFolderLayout topRight = factory.createFolder("topRight", // NON-NLS-1
                IPageLayout.RIGHT, 0.75f, factory.getEditorArea());
        topRight.addView(IPageLayout.ID_OUTLINE);

        IFolderLayout bottomLeft = factory.createFolder("bottomLeft", // NON-NLS-1
                IPageLayout.BOTTOM, 0.75f, "topLeft");
        bottomLeft.addView("org.eclipse.debug.ui.DebugView"); // NON-NLS-1

        IFolderLayout bottom = factory.createFolder("bottomRight", // NON-NLS-1
                IPageLayout.BOTTOM, 0.75f, factory.getEditorArea());
        bottom.addView(IPageLayout.ID_PROBLEM_VIEW);
        bottom.addView(IConsoleConstants.ID_CONSOLE_VIEW);
    }

    private void addActionSets() {
        factory.addActionSet("org.eclipse.debug.ui.launchActionSet"); // NON-NLS-1
        factory.addActionSet("org.eclipse.debug.ui.debugActionSet"); // NON-NLS-1
        factory.addActionSet("org.eclipse.debug.ui.profileActionSet"); // NON-NLS-1
        // factory.addActionSet("org.eclipse.team.ui.actionSet"); // NON-NLS-1
        factory.addActionSet("org.eclipse.ant.ui.actionSet.presentation"); // NON-NLS-1
        factory.addActionSet("org.eclipse.ui.edit.text.actionSet.navigation");
        factory.addActionSet("org.eclipse.ui.edit.text.actionSet.presentation");
        factory.addActionSet(IPageLayout.ID_NAVIGATE_ACTION_SET); // NON-NLS-1
    }

    private void addPerspectiveShortcuts() {
        factory.addPerspectiveShortcut("org.eclipse.ui.resourcePerspective"); // NON-NLS-1
        factory.addPerspectiveShortcut(
                "org.eclipse.egit.ui.GitRepositoryExploringPerspective"); // NON-NLS-1
    }

    private void addNewWizardShortcuts() {
        factory.addNewWizardShortcut("org.eclipse.ui.wizards.new.folder");// NON-NLS-1
        factory.addNewWizardShortcut("org.eclipse.ui.wizards.new.file");// NON-NLS-1
        factory.addNewWizardShortcut(Constants.WIZARD_NEW_PROJECT_ID);// NON-NLS-1
        factory.addNewWizardShortcut(Constants.WIZARD_NEW_FILE_ID);// NON-NLS-1
    }

    private void addViewShortcuts() {
        factory.addShowViewShortcut("org.eclipse.team.ui.GenericHistoryView"); // NON-NLS-1
        factory.addShowViewShortcut(IConsoleConstants.ID_CONSOLE_VIEW);
        factory.addShowViewShortcut(IPageLayout.ID_PROJECT_EXPLORER);
        factory.addShowViewShortcut(IPageLayout.ID_PROBLEM_VIEW);
        factory.addShowViewShortcut(IPageLayout.ID_OUTLINE);
    }

}
