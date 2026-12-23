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

import static at.laplace.tmpxplugin.ui.launch.LaunchConfigUtils.equalsResource;
import static at.laplace.tmpxplugin.ui.launch.LaunchConfigUtils.setResource;

import java.io.FileNotFoundException;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Status;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchConfigurationType;
import org.eclipse.debug.core.ILaunchConfigurationWorkingCopy;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.debug.ui.DebugUITools;
import org.eclipse.debug.ui.ILaunchShortcut;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Messages;
import at.laplace.tmpxplugin.Patterns;
import at.laplace.tmpxplugin.ui.properties.ProjectPropertyHelper;

/**
 * LaunchShortcut for executable files.
 * 
 * @author Andy Reek
 * @since 13.02.2006
 */
public class C64ULaunchShortcut implements ILaunchShortcut {

    /**
     * {@inheritDoc}
     */
    public void launch(ISelection selection, String mode) {
        if (!(selection instanceof IStructuredSelection structuredSelection)) {
            return;
        }

        Object firstSelection = structuredSelection.getFirstElement();

        if (!(firstSelection instanceof IFile file)) {
            Activator.getDefault().getLog().log(new Status(Status.ERROR,
                    Constants.PLUGIN_ID, Status.OK, Messages.LAUNCH_ERROR,
                    new FileNotFoundException(
                            "Selection is not an IFile " + firstSelection)));
            return;
        }

        IFile programFile = lookupProgram(file);
        var project = programFile.getProject();
        if (project == null || programFile == null) {
            Activator.getDefault().getLog().log(new Status(Status.ERROR,
                    Constants.PLUGIN_ID, Status.OK, Messages.LAUNCH_ERROR, new FileNotFoundException("C64 program (.prg) does not exist (yet)!")));
            return;
        }

        try {
            var config = findLaunchConfig(programFile);
            if (config == null) {
                var name = Messages.C64U_LAUNCH_CONFIG_NAME.formatted(programFile.getName(), project.getName());
                config = createLaunchConfig(name, programFile);
            }
            DebugUITools.launch(config, mode);
        } catch (CoreException e) {
            Activator.getDefault().getLog().log(new Status(Status.ERROR,
                    Constants.PLUGIN_ID, Status.OK, Messages.LAUNCH_ERROR, e));
        }
    }
    
    private static IFile lookupProgram(IFile file) {
        var extension = file.getFileExtension();
        boolean isProgram = extension != null
                && Patterns.EXTENSION_PATTERN_PROGRAM.matcher(extension)
                        .matches();
        // 1. use .prg-file
        if (isProgram) {
            return file;
        }
        
        var project = file.getProject();
        if (project == null) {
            // file does not belong to a project?
            return null;
        }
        
        // 2. check if a .prg-file with the same name exists in build-directory
        var scope = ProjectPropertyHelper.getStore(project);
        var buildDir = ProjectPropertyHelper.getBuildDir(scope);
        var programName = createProgramName(file.getName());
        var candidate = ProjectPropertyHelper.makeAbsoluteFile(project, buildDir, programName);
        if (candidate.isFile()) {
            var programFile = ASMUtils.findFile(candidate);
            if (programFile != null) {
                return programFile;
            }
        }
        
        // 3. check if a configured .prg-file exists in the project
        var output = ProjectPropertyHelper.getOutput(scope);
        candidate = ProjectPropertyHelper.makeAbsoluteFile(project, buildDir, output);
        if (candidate.isFile()) {
            return ASMUtils.findFile(candidate);
        }
        return null;
    }
    
    private static String createProgramName(String name) {
        int index = name.lastIndexOf('.');
        if (index != -1) {
            name = name.substring(0, index);
        }
        return name + ".prg";
    }

    private ILaunchConfiguration findLaunchConfig(IFile programFile) throws CoreException {
        ILaunchManager manager = DebugPlugin.getDefault().getLaunchManager();
        ILaunchConfigurationType type = manager.getLaunchConfigurationType(
                Constants.C64U_LAUNCH_CONFIG_TYPE_ID);
        ILaunchConfiguration[] configs = manager.getLaunchConfigurations(type);

        for (ILaunchConfiguration config : configs) {
            if (equalsResource(config, Constants.LAUNCH_FILE, programFile)) {
                return config;
            }
        }
        return null;
    }

    private ILaunchConfiguration createLaunchConfig(String name, IFile programFile) throws CoreException {
        ILaunchManager manager = DebugPlugin.getDefault().getLaunchManager();
        ILaunchConfigurationType type = manager.getLaunchConfigurationType(
                Constants.C64U_LAUNCH_CONFIG_TYPE_ID);
        ILaunchConfigurationWorkingCopy copy = type.newInstance(null,
                manager.generateLaunchConfigurationName(name));

        IPreferenceStore store = Activator.getDefault().getPreferenceStore();
        var host = store.getString(Constants.PREFERENCES_C64U_HOST);            
        copy.setAttribute(Constants.LAUNCH_HOST, host);
        setResource(copy, Constants.LAUNCH_FILE, programFile);
        copy.setAttribute(Constants.LAUNCH_ARGUMENTS, "");
        ILaunchConfiguration config = copy.doSave();
        return config;
    }

    /**
     * {@inheritDoc}
     */
    public void launch(IEditorPart editor, String mode) {
        IEditorInput input = editor.getEditorInput();
        ISelection selection = new StructuredSelection(
                input.getAdapter(IFile.class));
        launch(selection, mode);
    }
}
