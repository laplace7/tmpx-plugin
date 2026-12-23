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
import static at.laplace.tmpxplugin.ui.properties.ProjectPropertyHelper.makeAbsoluteFile;

import java.io.FileNotFoundException;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Status;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchConfigurationType;
import org.eclipse.debug.core.ILaunchConfigurationWorkingCopy;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.debug.ui.DebugUITools;
import org.eclipse.debug.ui.ILaunchShortcut;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.statushandlers.StatusManager;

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
public class ASMLaunchShortcut implements ILaunchShortcut {

	/**
	 * {@inheritDoc}
	 */
	public void launch(ISelection selection, String mode) {
		if (!(selection instanceof IStructuredSelection structuredSelection)) {
			return;
		}

		Object firstSelection = structuredSelection.getFirstElement();

		if (!(firstSelection instanceof IFile file)) {
			Activator.getDefault().getLog().log(
					new Status(Status.ERROR, Constants.PLUGIN_ID, Status.OK,
							Messages.LAUNCH_ERROR, new FileNotFoundException("Selection is not an IFile " + firstSelection)));
			return;
		}
		
		var extension = file.getFileExtension();
		boolean isProgram = extension != null && Patterns.EXTENSION_PATTERN_PROGRAM.matcher(extension).matches();
		boolean isSource = extension != null && Patterns.EXTENSION_PATTERN_MAINFILES.matcher(extension).matches();
		if (extension == null || !(isProgram || isSource)){
			Activator.getDefault().getLog().log(
					new Status(Status.ERROR, Constants.PLUGIN_ID, Status.OK,
							Messages.LAUNCH_ERROR, new FileNotFoundException("Selection does not have the right extension "  + file.getName())));
			return;
		}

        var project = file.getProject();
        var settings = ProjectPropertyHelper.getStore(project);
        String buildDir = ProjectPropertyHelper.getBuildDir(settings);        
        var output = ProjectPropertyHelper.getOutput(settings);
        var list = ProjectPropertyHelper.getListFile(settings);
        
        var buildFolder = ASMUtils.findFolder(makeAbsoluteFile(project, buildDir));
        var outputFile = ASMUtils.findFile(makeAbsoluteFile(project, buildDir, output));
        var listFile = ASMUtils.findFile(makeAbsoluteFile(project, buildDir, list));
        
        if (buildFolder == null || outputFile == null || listFile == null) {
            Status status = new Status(Status.ERROR, Constants.PLUGIN_ID, Messages.LAUNCH_CONFIG_ERROR);
            StatusManager.getManager().handle(status,StatusManager.SHOW);
            return;
        }

		try {
		    var config = findLaunchConfig(buildFolder, outputFile, listFile);
		    if (config == null) {
		        var name = Messages.EMULATOR_LAUNCH_CONFIG_NAME.formatted(output, project.getName());
		        config = createLaunchConfig(name, buildFolder, outputFile, listFile);
		    }
			DebugUITools.launch(config, mode);
		} catch (CoreException e) {
			Activator.getDefault().getLog().log(
					new Status(Status.ERROR, Constants.PLUGIN_ID, Status.OK,
							Messages.LAUNCH_ERROR, e));
		}
	}
	
	private ILaunchConfiguration findLaunchConfig(IFolder buildDir, IFile output, IFile list) throws CoreException {
        ILaunchManager manager = DebugPlugin.getDefault().getLaunchManager();
        ILaunchConfigurationType type = manager.getLaunchConfigurationType(Constants.LAUNCH_EMULATOR_CONFIG_TYPE_ID);
        ILaunchConfiguration[] configs = manager.getLaunchConfigurations(type);

        for (ILaunchConfiguration config : configs) {
            if (equalsResource(config, Constants.LAUNCH_FILE, output) &&
                equalsResource(config, Constants.LAUNCH_WORKING_DIRECTORY,buildDir) &&
                equalsResource(config, Constants.LAUNCH_LIST_FILE, list)) {
                return config;
            }
        }
        return null;
	}
	
	private ILaunchConfiguration createLaunchConfig(String name, IFolder buildDir, IFile output, IFile list) throws CoreException {
        ILaunchManager manager = DebugPlugin.getDefault().getLaunchManager();
        ILaunchConfigurationType type = manager.getLaunchConfigurationType(Constants.LAUNCH_EMULATOR_CONFIG_TYPE_ID);
        ILaunchConfigurationWorkingCopy copy = type.newInstance(
                null,
                manager.generateLaunchConfigurationName(name));
        setResource(copy, Constants.LAUNCH_FILE, output);
        setResource(copy, Constants.LAUNCH_WORKING_DIRECTORY, buildDir);
        setResource(copy, Constants.LAUNCH_LIST_FILE, list);
        copy.setAttribute(Constants.LAUNCH_DEBUG_USE_VICE_MONITOR, false);
        copy.setAttribute(Constants.LAUNCH_ARGUMENTS, Constants.DEFAULT_LAUNCH_ARGUMENTS);
        ILaunchConfiguration config = copy.doSave();
        return config;
	}

	/**
	 * {@inheritDoc}
	 */
	public void launch(IEditorPart editor, String mode) {
		IEditorInput input = editor.getEditorInput();
		ISelection selection = new StructuredSelection(input.getAdapter(IFile.class));
		launch(selection, mode);
	}
}
