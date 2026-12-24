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

import org.eclipse.debug.ui.AbstractLaunchConfigurationTab;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Text;

import at.laplace.tmpxplugin.Messages;
import at.laplace.tmpxplugin.ui.ResourceChooser;

/**
 * 
 * 
 * @author Andy Reek
 * @since 13.02.2006
 */
public abstract class AbstractTab extends AbstractLaunchConfigurationTab {

    private boolean useListener;
    protected ModifyListener listener;

    /**
     * {@inheritDoc}
     */
    public void createControl(Composite parent) {
        useListener = true;
        listener = new ModifyListener() {
            public void modifyText(ModifyEvent e) {
                if (useListener) {
                    updateLaunchConfigurationDialog();
                }
            }
        };
    }

    public void setUseListener(boolean useListener) {
        this.useListener = useListener;
    }

    protected Text createFileChooser(String labelText, String message,
            Composite parent) {
        var text = ResourceChooser.forFile(labelText,
                Messages.LAUNCH_SELECT_FILE, message, parent);
        text.addModifyListener(listener);
        return text;
    }

    protected Text createDirectoryChooser(String labelText, String message,
            Composite parent) {
        var text = ResourceChooser.forFolder(labelText,
                Messages.LAUNCH_SELECT_FOLDER, message, parent);
        text.addModifyListener(listener);
        return text;
    }

    protected Button createCheckBox(String label, Composite container) {
        var button = new Button(container, SWT.CHECK);
        var data = new GridData(GridData.FILL_HORIZONTAL);
        data.horizontalSpan = 3;
        button.setLayoutData(data);
        button.setText(label);
        button.addSelectionListener(new SelectionAdapter() {
            
            @Override
            public void widgetSelected(SelectionEvent e) {
                if (useListener) {
                    updateLaunchConfigurationDialog();
                }
            }
        });
        return button;
    }

    protected Text createTextArea(String label, Composite parent) {
        Group group = new Group(parent, SWT.NONE);
        group.setLayout(new GridLayout());
        var data = new GridData(GridData.FILL_BOTH);
        data.horizontalSpan = 3;
        group.setLayoutData(data);
        group.setText(label);

        var text = new Text(group,
                SWT.MULTI | SWT.WRAP | SWT.BORDER | SWT.V_SCROLL);
        data = new GridData(GridData.FILL_BOTH);
        data.heightHint = 40;
        data.widthHint = 100;
        text.setLayoutData(data);
        text.addModifyListener(listener);
        return text;
    }

}
