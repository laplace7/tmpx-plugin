package at.laplace.tmpxplugin.ui.refactoring.rename;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.ltk.core.refactoring.RefactoringStatus;
import org.eclipse.ltk.ui.refactoring.RefactoringWizard;
import org.eclipse.ltk.ui.refactoring.UserInputWizardPage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

public class RenameSymbolWizard extends RefactoringWizard {

    public RenameSymbolWizard(RenameSymbolRefactoring refactoring) {
        super(refactoring, WIZARD_BASED_USER_INTERFACE | PREVIEW_EXPAND_FIRST_NODE);
        setDefaultPageTitle("Rename Symbol");
    }

    @Override
    protected void addUserInputPages() {
        addPage(new RenameInputPage((RenameSymbolRefactoring) getRefactoring()));
    }

    private static class RenameInputPage extends UserInputWizardPage {
        private final RenameSymbolRefactoring refactoring;
        private Text nameField;

        public RenameInputPage(RenameSymbolRefactoring refactoring) {
            super("RenameInputPage");
            this.refactoring = refactoring;
        }

        @Override
        public void createControl(Composite parent) {
            Composite composite = new Composite(parent, SWT.NONE);
            composite.setLayout(new GridLayout(2, false));

            new Label(composite, SWT.NONE).setText("New name:");
            nameField = new Text(composite, SWT.BORDER);
            nameField.setLayoutData(new GridData(GridData.FILL_HORIZONTAL));
            nameField.setText(refactoring.getOldName());
            nameField.selectAll();

            nameField.addModifyListener(e -> validateInput());

            setControl(composite);
            validateInput();
        }
        
        @Override
        public void setVisible(boolean visible) {
            super.setVisible(visible);
            if (visible && nameField != null && !nameField.isDisposed()) {
                nameField.setFocus();
                nameField.selectAll();
            }
        }

        private void validateInput() {
            refactoring.setNewName(nameField.getText());
            RefactoringStatus status = refactoring.checkFinalConditions(new NullProgressMonitor());
            setPageComplete(status);
        }
    }

}
