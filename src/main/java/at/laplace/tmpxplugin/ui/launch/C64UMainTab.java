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
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Messages;
import at.laplace.tmpxplugin.ui.ResourceChooser;

/**
 * Tab for main.
 * 
 * @author Andy Reek
 * @since 13.02.2006
 */
public class C64UMainTab extends AbstractTab {

    private Text host = null;
    private Text textFile = null;

    /**
     * {@inheritDoc}
     */
    public void createControl(Composite parent) {
        super.createControl(parent);
        listener = new ModifyListener() {
            public void modifyText(ModifyEvent e) {
                updateLaunchConfigurationDialog();
            }
        };

        Composite composite = new Composite(parent, parent.getStyle());
        composite.setLayout(new GridLayout(3, false));
        composite.setLayoutData(new GridData(GridData.FILL_BOTH));
        setControl(composite);

        Label label = new Label(composite, SWT.NONE);
        label.setText(Messages.LAUNCH_HOST);

        host = new Text(composite, SWT.SINGLE | SWT.BORDER);
        var gridData = new GridData(GridData.FILL_HORIZONTAL);
        gridData.horizontalSpan = 2;
        host.setLayoutData(gridData);
        host.addModifyListener(listener);

        textFile = ResourceChooser.forFile(Messages.LAUNCH_EXECFILE,
                Messages.LAUNCH_SELECT_FILE, Messages.LAUNCH_SELECT_FILE_DESC,
                composite);
        textFile.addModifyListener(listener);
    }

    /**
     * {@inheritDoc}
     */
    public void setDefaults(ILaunchConfigurationWorkingCopy configuration) {
        configuration.setAttribute(Constants.LAUNCH_HOST, "");
        configuration.setAttribute(Constants.LAUNCH_FILE, "");
    }

    /**
     * {@inheritDoc}
     */
    public void initializeFrom(ILaunchConfiguration configuration) {
        try {
            setUseListener(false);
            host.setText(configuration.getAttribute(Constants.LAUNCH_HOST, ""));

            textFile.setText(
                    configuration.getAttribute(Constants.LAUNCH_FILE, ""));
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
        configuration.setAttribute(Constants.LAUNCH_HOST, host.getText());
        configuration.setAttribute(Constants.LAUNCH_FILE, textFile.getText());
    }

    /**
     * {@inheritDoc}
     */
    public String getName() {
        return Messages.C64U_MAIN_LAUNCH_TAB;
    }
}
