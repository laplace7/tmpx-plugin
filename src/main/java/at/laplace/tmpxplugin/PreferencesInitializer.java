package at.laplace.tmpxplugin;

import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.AbstractPreferenceInitializer;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Display;

import at.laplace.tmpxplugin.ui.debug.ViceHexRendering.TextMode;

public class PreferencesInitializer extends AbstractPreferenceInitializer {
    
    private static final String DEFAULT_DEBUGGER = Platform.OS.isWindows()
            ? "C:\\Program Files\\VICE\\x64sc.exe"
            : "/usr/bin/x64";
    

    @Override
    public void initializeDefaultPreferences() {
        IPreferenceStore store = Activator.getDefault().getPreferenceStore();
        
        Display display = Display.getCurrent();
        
        store.setDefault(Constants.PREFERENCES_THEME, "light");
        for (var attr : Themes.LIGHT_THEME) {
            var color = new Color(display, attr.r(), attr.g(), attr.b());
            var bold = attr.bold();
            var italic = attr.italic();
            String textAttribute = TextAttributeConverter.textAttributesToPreferenceData(color, bold, italic);
            store.setDefault(attr.key(), textAttribute);            
        }

        store.setDefault(Constants.PREFERENCES_COMPILER_NAME,"");
        store.setDefault(Constants.PROPERTY_TEMPLATES, "");
        store.setDefault(Constants.PREFERENCES_COMPILER_PARAMS, "");
        store.setDefault(Constants.PREFERENCES_DEBUGGER_NAME, DEFAULT_DEBUGGER);
        store.setDefault(Constants.PREFERENCES_DEBUGGER_PARAMS, "");
        store.setDefault(Constants.PREFERENCES_C64U_HOST, "10.0.0.164");

        // code formatter
        store.setDefault(Constants.PREFERENCES_FORMATTER_INSTR_COL, 9);
        store.setDefault(Constants.PREFERENCES_FORMATTER_EQUALS_COL, 1);
        store.setDefault(Constants.PREFERENCES_FORMATTER_VAR_COL, 1);
        store.setDefault(Constants.PREFERENCES_FORMATTER_ORIGIN_COL, 9);
        
        store.setDefault(Constants.PREFERENCES_FORMATTER_BRANCH_DIRECTIVE_COL, 9);
        
        store.setDefault(Constants.PREFERENCES_FORMATTER_LINE_COMMENT_COL, 1);
        store.setDefault(Constants.PREFERENCES_FORMATTER_SUFFIX_COMMENT_COL, 1);
        
        store.setDefault(Constants.PREFERENCES_FORMATTER_COMMA_SEP, true);
        store.setDefault(Constants.PREFERENCES_FORMATTER_EQUALS_SEP, true);

        store.setDefault(Constants.PREFERENCES_OUTLINE_LINK_WITH_EDITOR, false);
        store.setDefault(Constants.PREFERENCES_OUTLINE_GROUPED, true);
        store.setDefault(Constants.PREFERENCES_OUTLINE_SORTED, true);
        
        store.setDefault(Constants.PREFERENCES_CONSOLE_REVEAL, true);
        store.setDefault(Constants.PREFERENCES_MEMORY_TEXT_MODE, TextMode.SCREEN_CODE.name());
        
    }

}
