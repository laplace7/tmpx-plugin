package at.laplace.tmpxplugin.ui.preferences;

import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.preference.StringFieldEditor;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Messages;


/**
 * Preferences Page for C64U
 */
public class PreferencesC64U extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {

  /**
   * The constructor.
   */
  public PreferencesC64U() {
    super(FieldEditorPreferencePage.GRID);

    // noDefaultAndApplyButton();

    setPreferenceStore(Activator.getDefault().getPreferenceStore());
  }

  /**
   * {@inheritDoc}
   */
  protected void createFieldEditors() {
    Composite parent = getFieldEditorParent();
    
    var host = new StringFieldEditor(Constants.PREFERENCES_C64U_HOST, Messages.LAUNCH_HOST, parent);
    var tooltip = "Hostname or IP of the C64 Ultimate (e.g. 10.0.0.164)";
    host.getLabelControl(parent).setToolTipText(tooltip);
    host.getTextControl(parent).setToolTipText(tooltip);
    addField(host);
  }

  /**
   * {@inheritDoc}
   */
  public void init(IWorkbench workbench) {
  }
}
