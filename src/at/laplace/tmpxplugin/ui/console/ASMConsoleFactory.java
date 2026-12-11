package at.laplace.tmpxplugin.ui.console;

import org.eclipse.ui.console.ConsolePlugin;
import org.eclipse.ui.console.IConsoleFactory;

import at.laplace.tmpxplugin.Activator;

public class ASMConsoleFactory implements IConsoleFactory {

    @Override
    public void openConsole() {
        var console = Activator.getConsole().getConsole();
        ConsolePlugin.getDefault().getConsoleManager().showConsoleView(console);
    }

}
