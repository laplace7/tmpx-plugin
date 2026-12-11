package at.laplace.tmpxplugin.ui.console;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.ui.console.IConsole;
import org.eclipse.ui.console.IConsoleConstants;
import org.eclipse.ui.console.IConsolePageParticipant;
import org.eclipse.ui.console.MessageConsole;
import org.eclipse.ui.part.IPageBookViewPage;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Icons;

public class ASMConsolePageParticipant implements IConsolePageParticipant {

    @Override
    public <T> T getAdapter(Class<T> adapter) {
        return null;
    }

    @Override
    public void init(IPageBookViewPage page, IConsole console) {
        if (console instanceof MessageConsole messageConsole && Constants.CONSOLE_ID.equals(messageConsole.getType())) {
            IToolBarManager toolbar = page.getSite().getActionBars().getToolBarManager();
            
            final var store = Activator.getDefault().getPreferenceStore();
            var reveal = store.getBoolean(Constants.PREFERENCES_CONSOLE_REVEAL);
            
            Action revealAction = new Action("Show Console on Output", IAction.AS_CHECK_BOX) {
                @Override
                public void run() {
                    boolean isChecked = isChecked();
                    store.setValue(Constants.PREFERENCES_CONSOLE_REVEAL, isChecked);
                    var stream = Activator.getConsole().getStream();
                    if (stream != null) {
                        stream.setActivateOnWrite(isChecked);
                    }
                }
            };
            
            revealAction.setChecked(reveal);
            revealAction.setImageDescriptor(Activator.getImageDescriptor(Icons.CONSOLE_REVEAL));
            revealAction.setToolTipText("Reveal Console when output is written");

            toolbar.appendToGroup(IConsoleConstants.OUTPUT_GROUP, revealAction);
        }
    }

    @Override
    public void dispose() {
    }

    @Override
    public void activated() {
    }

    @Override
    public void deactivated() {
    }

}
