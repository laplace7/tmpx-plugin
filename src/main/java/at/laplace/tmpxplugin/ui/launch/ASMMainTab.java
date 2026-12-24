/*
 Kick Assembler plugin - An Eclipse plugin for convenient Kick Assembling
 Copyright (c) 2012 - P-a Backstrom <pa.backstrom@gmail.com>
 
 Based on ASMPlugin - http://sourceforge.net/projects/asmplugin/
 Copyright (c) 2006 - Andy Reek, D. Mitte
 
 This program is free software; you can redistribute it and/or
 modify it under the terms of the GNU General Public License
 as published by the Free Software Foundation; either version 2
 of the License, or (at your option) any later version.

 This program is distributed in the hope that it will be useful,
 but WITHOUT ANY WARRANTY; without even the implied warranty of
 MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 GNU General Public License for more details.

 You should have received a copy of the GNU General Public License
 along with this program; if not, write to the Free Software
 Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301, USA.
*/
package at.laplace.tmpxplugin.ui.launch;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Status;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchConfigurationWorkingCopy;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Text;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Messages;

/**
 * Tab for main.
 * 
 * @author Andy Reek
 * @since 13.02.2006
 */
public class ASMMainTab extends AbstractTab {

    private Text textFile;
    private Button useViceMonitor;
    private Text lstFile;
    private Text textArguments;
    private Text textWorkingDirectory;

    /**
     * {@inheritDoc}
     */
    public void createControl(Composite parent) {
        super.createControl(parent);

        Composite container = new Composite(parent, parent.getStyle());
        container.setLayout(new GridLayout(3, false));
        container.setLayoutData(new GridData(GridData.FILL_BOTH));
        setControl(container);

        textFile = createFileChooser(Messages.LAUNCH_EXECFILE,
                Messages.LAUNCH_SELECT_FILE_DESC, container);
        useViceMonitor = createCheckBox(Messages.LAUNCH_USE_VICE_MONITOR,
                container);
        lstFile = createFileChooser(Messages.LAUNCH_LIST_FILE,
                Messages.LAUNCH_LIST_FILE_DESC, container);

        textArguments = createTextArea(Messages.LAUNCH_ARGUMENTS, container);
        textWorkingDirectory = createDirectoryChooser(Messages.LAUNCH_WORKDIR,
                Messages.LAUNCH_SELWORKDIR, container);
    }

    /**
     * {@inheritDoc}
     */
    public void setDefaults(ILaunchConfigurationWorkingCopy configuration) {
        configuration.setAttribute(Constants.LAUNCH_FILE, "");
        configuration.setAttribute(Constants.LAUNCH_DEBUG_USE_VICE_MONITOR,
                false);
        configuration.setAttribute(Constants.LAUNCH_ARGUMENTS,
                Constants.DEFAULT_LAUNCH_ARGUMENTS);
        configuration.setAttribute(Constants.LAUNCH_WORKING_DIRECTORY, "");
    }

    /**
     * {@inheritDoc}
     */
    public void initializeFrom(ILaunchConfiguration configuration) {
        try {
            setUseListener(false);
            textFile.setText(
                    configuration.getAttribute(Constants.LAUNCH_FILE, ""));
            lstFile.setText(
                    configuration.getAttribute(Constants.LAUNCH_LIST_FILE, ""));
            useViceMonitor.setSelection(configuration.getAttribute(
                    Constants.LAUNCH_DEBUG_USE_VICE_MONITOR, false));
            textArguments.setText(
                    configuration.getAttribute(Constants.LAUNCH_ARGUMENTS,
                            Constants.DEFAULT_LAUNCH_ARGUMENTS));
            textWorkingDirectory.setText(configuration
                    .getAttribute(Constants.LAUNCH_WORKING_DIRECTORY, ""));

        } catch (CoreException e) {
            Activator.getDefault().getLog()
                    .log(new Status(Status.ERROR, Constants.PLUGIN_ID,
                            Status.OK, Messages.LOAD_LAUNCH_CONFIG_ERROR, e));
        } finally {
            setUseListener(true);
        }
    }

    /**
     * {@inheritDoc}
     */
    public void performApply(ILaunchConfigurationWorkingCopy configuration) {
        configuration.setAttribute(Constants.LAUNCH_FILE, textFile.getText());
        configuration.setAttribute(Constants.LAUNCH_LIST_FILE,
                lstFile.getText());
        configuration.setAttribute(Constants.LAUNCH_DEBUG_USE_VICE_MONITOR,
                useViceMonitor.getSelection());
        configuration.setAttribute(Constants.LAUNCH_ARGUMENTS,
                textArguments.getText());
        configuration.setAttribute(Constants.LAUNCH_WORKING_DIRECTORY,
                textWorkingDirectory.getText());
    }

    /**
     * {@inheritDoc}
     */
    public String getName() {
        return Messages.VICE_MAIN_LAUNCH_TAB;
    }
}
