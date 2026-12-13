package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.jface.text.templates.TemplateContextType;

import at.laplace.tmpxplugin.Constants;

public class ASMTemplateContextType extends TemplateContextType {
    
    public static final ASMTemplateContextType DEFAULT;
    
    static {
        DEFAULT = new ASMTemplateContextType();
        DEFAULT.setId(Constants.TEMPLATE_TYPE_ID);
        DEFAULT.setName("TMP Templates");
    }
    
}
