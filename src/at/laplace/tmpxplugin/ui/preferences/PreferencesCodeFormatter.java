package at.laplace.tmpxplugin.ui.preferences;

import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.preference.IntegerFieldEditor;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;


/**
 * Preferences Page for C64U
 */
public class PreferencesCodeFormatter extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {

  /**
   * The constructor.
   */
  public PreferencesCodeFormatter() {
    super(FieldEditorPreferencePage.GRID);
    setPreferenceStore(Activator.getDefault().getPreferenceStore());
  }

  /**
   * {@inheritDoc}
   */
  protected void createFieldEditors() {
    Composite parent = getFieldEditorParent();
    
    IntegerFieldEditor numberField;
    
    numberField = new IntegerFieldEditor(Constants.PREFERENCES_FORMATTER_ORIGIN_COL, "*= Column:", parent);
    numberField.setValidRange(-1, 120);
    addField(numberField);

    numberField = new IntegerFieldEditor(Constants.PREFERENCES_FORMATTER_EQUALS_COL, "= Column:", parent);
    numberField.setValidRange(-1, 120);
    addField(numberField);

    numberField = new IntegerFieldEditor(Constants.PREFERENCES_FORMATTER_VAR_COL, ".var Column:", parent);
    numberField.setValidRange(-1, 120);
    addField(numberField);

    numberField = new IntegerFieldEditor(Constants.PREFERENCES_FORMATTER_INSTR_COL, "Instruction Column:", parent);
    numberField.setValidRange(-1, 120);
    addField(numberField);

    numberField = new IntegerFieldEditor(Constants.PREFERENCES_FORMATTER_BRANCH_DIRECTIVE_COL, "Branch Directive Column:", parent);
    numberField.setValidRange(-1, 120);
    addField(numberField);

    numberField = new IntegerFieldEditor(Constants.PREFERENCES_FORMATTER_LINE_COMMENT_COL, "Line Comment Column:", parent);
    numberField.setValidRange(-1, 120);
    addField(numberField);

    numberField = new IntegerFieldEditor(Constants.PREFERENCES_FORMATTER_SUFFIX_COMMENT_COL, "Suffic Comment Column:", parent);
    numberField.setValidRange(-1, 120);
    addField(numberField);

    BooleanFieldEditor boolField;
    boolField = new BooleanFieldEditor(Constants.PREFERENCES_FORMATTER_COMMA_SEP, "Space after comma", parent);
    addField(boolField);

    boolField = new BooleanFieldEditor(Constants.PREFERENCES_FORMATTER_EQUALS_SEP, "Space after equals", parent);
    addField(boolField);
  }

  /**
   * {@inheritDoc}
   */
  public void init(IWorkbench workbench) {
  }
}
