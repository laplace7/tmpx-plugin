package at.laplace.tmpxplugin.ui.perspectives;

import org.eclipse.debug.ui.IDebugUIConstants;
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
        IFolderLayout topLeft = factory.createFolder("topLeft", 
                IPageLayout.LEFT, 0.25f, factory.getEditorArea());
        topLeft.addView(IPageLayout.ID_PROJECT_EXPLORER);
        topLeft.addPlaceholder(Constants.NAVIGATOR_ID);

        IFolderLayout topRight = factory.createFolder("topRight", 
                IPageLayout.RIGHT, 0.75f, factory.getEditorArea());
        topRight.addView(IPageLayout.ID_OUTLINE);
        topRight.addView(IDebugUIConstants.ID_BREAKPOINT_VIEW);
        topRight.addPlaceholder(IPageLayout.ID_OUTLINE);
        topRight.addPlaceholder(IDebugUIConstants.ID_BREAKPOINT_VIEW);

        IFolderLayout bottomLeft = factory.createFolder("bottomLeft", 
                IPageLayout.BOTTOM, 0.75f, "topLeft");
        bottomLeft.addView(IDebugUIConstants.ID_DEBUG_VIEW);

        IFolderLayout bottomRight = factory.createFolder("bottomRight", 
                IPageLayout.BOTTOM, 0.75f, "topRight");
        // We do not show the registers view by default,
        // as the register group is collapsed by default.
        // bottomRight.addView(IDebugUIConstants.ID_REGISTER_VIEW);        
        // We show the registers as a flat variable list by default.
        bottomRight.addView(IDebugUIConstants.ID_VARIABLE_VIEW);
        bottomRight.addView(IDebugUIConstants.ID_EXPRESSION_VIEW);
        bottomRight.addPlaceholder(IDebugUIConstants.ID_VARIABLE_VIEW);
        bottomRight.addPlaceholder(IDebugUIConstants.ID_EXPRESSION_VIEW);
        bottomRight.addPlaceholder(IDebugUIConstants.ID_REGISTER_VIEW);
        
        IFolderLayout bottom = factory.createFolder("bottomRight", 
                IPageLayout.BOTTOM, 0.75f, factory.getEditorArea());
        bottom.addView(IPageLayout.ID_PROBLEM_VIEW);
        bottom.addView(IConsoleConstants.ID_CONSOLE_VIEW);
        bottom.addView(IDebugUIConstants.ID_MEMORY_VIEW);
        bottom.addPlaceholder(IConsoleConstants.ID_CONSOLE_VIEW);
        bottom.addPlaceholder(IDebugUIConstants.ID_MEMORY_VIEW);
    }

    private void addActionSets() {
        factory.addActionSet("org.eclipse.debug.ui.launchActionSet"); 
        factory.addActionSet("org.eclipse.debug.ui.debugActionSet"); 
        factory.addActionSet("org.eclipse.debug.ui.profileActionSet"); 
        // factory.addActionSet("org.eclipse.team.ui.actionSet"); 
        factory.addActionSet("org.eclipse.ant.ui.actionSet.presentation"); 
        factory.addActionSet("org.eclipse.ui.edit.text.actionSet.navigation");
        factory.addActionSet("org.eclipse.ui.edit.text.actionSet.presentation");
        factory.addActionSet(IPageLayout.ID_NAVIGATE_ACTION_SET); 
    }

    private void addPerspectiveShortcuts() {
        factory.addPerspectiveShortcut("org.eclipse.ui.resourcePerspective"); 
        factory.addPerspectiveShortcut(
                "org.eclipse.egit.ui.GitRepositoryExploringPerspective"); 
    }

    private void addNewWizardShortcuts() {
        factory.addNewWizardShortcut("org.eclipse.ui.wizards.new.folder");
        factory.addNewWizardShortcut("org.eclipse.ui.wizards.new.file");
        factory.addNewWizardShortcut(Constants.WIZARD_NEW_PROJECT_ID);
        factory.addNewWizardShortcut(Constants.WIZARD_NEW_FILE_ID);
    }

    private void addViewShortcuts() {
        factory.addShowViewShortcut("org.eclipse.team.ui.GenericHistoryView"); 
        factory.addShowViewShortcut(IConsoleConstants.ID_CONSOLE_VIEW);
        factory.addShowViewShortcut(IPageLayout.ID_PROJECT_EXPLORER);
        factory.addShowViewShortcut(IPageLayout.ID_PROBLEM_VIEW);
        factory.addShowViewShortcut(IPageLayout.ID_OUTLINE);
        factory.addShowViewShortcut(IDebugUIConstants.ID_BREAKPOINT_VIEW);
        factory.addShowViewShortcut(IConsoleConstants.ID_CONSOLE_VIEW);
        factory.addShowViewShortcut(IDebugUIConstants.ID_EXPRESSION_VIEW);        
        factory.addShowViewShortcut(IDebugUIConstants.ID_MEMORY_VIEW);
        factory.addShowViewShortcut(IDebugUIConstants.ID_REGISTER_VIEW);
        factory.addShowViewShortcut(IDebugUIConstants.ID_VARIABLE_VIEW);
    }

}
