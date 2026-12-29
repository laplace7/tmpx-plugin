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
package at.laplace.tmpxplugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.IResourceDeltaVisitor;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.ui.statushandlers.StatusManager;

import at.laplace.tmpxplugin.symbols.DebugSymbols;
import at.laplace.tmpxplugin.ui.properties.ProjectPropertyHelper;

/**
 * Builder for ASM-Files.
 * 
 * @author Andy Reek
 * @since 25.11.2005
 */
public class TmpBuilder extends IncrementalProjectBuilder {

    private IProgressMonitor monitor;

    public TmpBuilder() {
        // Leave comments for debugging
        // Activator.getConsole().bringConsoleToFront();
        // Activator.getConsole().println("TmpBuilder created");
    }

    @Override
    protected IProject[] build(int kind, Map<String, String> args,
            IProgressMonitor monitor) throws CoreException {
        // Leave comments for debugging
        // Activator.getConsole().bringConsoleToFront();
        // Activator.getConsole().println("TmpBuilder build");

        this.monitor = monitor;

        try {
            IResourceDelta delta = getDelta(getProject());
            if (kind == IncrementalProjectBuilder.FULL_BUILD
                    || kind == IncrementalProjectBuilder.CLEAN_BUILD
                    || delta == null) {
                fullBuild(monitor);
            } else {
                incrementalBuild(delta, monitor);
            }
        } catch (CoreException ex) {
            Status status = new Status(Status.ERROR, Constants.PLUGIN_ID,
                    "Problems while compiling", ex);
            StatusManager.getManager().handle(status, StatusManager.SHOW);
        }

        return null;
    }

    /**
     * Builds the whole project.
     * 
     * @param monitor
     *            A monitor.
     * @throws CoreException
     */
    private void fullBuild(IProgressMonitor monitor) throws CoreException {
        IProject project = getProject();
        monitor.beginTask(Messages.BUILDING_TITLE, 100);
        monitor.subTask(Messages.BUILDING_TEXT_COMPILE);
        if (project.hasNature(Constants.NATURE_ID)) {
            compileProject(project);
        }
        monitor.done();
        project.refreshLocal(IResource.DEPTH_INFINITE, null);
    }

    @Override
    protected void clean(IProgressMonitor monitor) throws CoreException {
        var project = getProject();
        var settings = ProjectPropertyHelper.getStore(project);
        IFile output = ProjectPropertyHelper.getOutputFile(project, settings);

        // only try to delete the known output and list file
        if (output != null) {
            deleteFile(output, monitor);
        }

        IFile listFile = ProjectPropertyHelper.getListFile(project, settings);
        if (listFile != null) {
            deleteFile(listFile, monitor);
        }
    }

    private void deleteFile(IFile file, IProgressMonitor monitor)
            throws CoreException {
        if (file.exists()) {
            file.delete(true, monitor);
        }
    }

    /**
     * Builds only the project delta.
     * 
     * @param delta
     *            The given delta.
     * @param monitor
     *            A monitor.
     * @throws CoreException
     */
    private void incrementalBuild(IResourceDelta delta,
            IProgressMonitor monitor) throws CoreException {
        IProject project = getProject();
        monitor.beginTask(Messages.BUILDING_TITLE, 100);
        monitor.subTask(Messages.BUILDING_TEXT_COMPILE);
        var changeDetector = new MyIncrementalBuildVisitor();
        delta.accept(changeDetector);
        if (changeDetector.hasChanged) {
            compileProject(project);
        }
        monitor.done();
        project.refreshLocal(IResource.DEPTH_INFINITE, null);
    }

    /**
     * Compiles a given file.
     * 
     * @param file
     *            The file to be compiled.
     * @throws CoreException
     * @throws IOException
     */
    private void compileProject(IProject project) throws CoreException {

        var settings = ProjectPropertyHelper.getStore(project);
        IFolder destFolder = ProjectPropertyHelper.getBuildFolder(project, settings);

        try {
            destFolder.refreshLocal(IFolder.NONE, null);
            if (!destFolder.exists()) {
                destFolder.create(IResource.NONE, true, null);
                destFolder.setDerived(true, null);
            }
        } catch (CoreException e) {
        }

        String cmdLine[] = createCommandLine(project);
        if (cmdLine == null) {
            Problems.deleteMarkers(project);
            Problems.createMarker(project, Messages.LAUNCH_CONFIG_ERROR, -1, -1, -1, IMarker.SEVERITY_ERROR);
            return;
        }

        IFolder sourceDir = ProjectPropertyHelper.getSourceFolder(project, settings);
        new TmpLauncher().launch(sourceDir, cmdLine, project, monitor);
        try {
            destFolder.refreshLocal(IResource.DEPTH_INFINITE, null);
        } catch (CoreException e) {
        } finally {
            updateDebugSymbols(project);
        }
    }
    
    private void updateDebugSymbols(IProject project) {
        DebugSymbols.removeSymbols(project);
        IPreferenceStore settings = ProjectPropertyHelper.getStore(project);
        IPath listFile = ProjectPropertyHelper.getListPath(project, settings);
        if (listFile == null) {
            return;
        }
        IFile file = ASMUtils.findFile(listFile.toFile());
        if (file == null) {
            return;
        }
        var scope = new DebugSymbols().read(file, new NullProgressMonitor());
        if (scope != null) {
            DebugSymbols.replaceSymbols(project, scope);
        }
    }

    private static String[] createCommandLine(IProject project) {
        IPreferenceStore preferences = Activator.getDefault()
                .getPreferenceStore();
        IPreferenceStore settings = ProjectPropertyHelper.getStore(project);

        String compiler = ProjectPropertyHelper.getCompiler(settings);
        if (compiler == null || (compiler.trim().isEmpty()))
            compiler = preferences
                    .getString(Constants.PREFERENCES_COMPILER_NAME);

        if ((compiler == null) || (compiler.trim().isEmpty()))
            return null;

        compiler = compiler.trim();
        File f = new File(compiler);
        if (!f.exists() || !f.canRead())
            return null;

        IPath buildDir = ProjectPropertyHelper.getBuildPath(project, settings);
        if (buildDir == null) {
            return null;
        }

        IPath input = ProjectPropertyHelper.getInputPath(project, settings);
        if (input == null) {
            return null;
        }

        IPath output = ProjectPropertyHelper.getOutputPath(project, settings);
        if (output == null) {
            return null;
        }

        // $tmpx -i $source -l $target/$program.lst -o $target/$program.prg
        var cmdArray = new ArrayList<String>();
        cmdArray.add(compiler);

        cmdArray.add("-i");
        cmdArray.add(input.toOSString());

        IPath listFile = ProjectPropertyHelper.getListPath(project, settings);
        if (listFile != null) {
            cmdArray.add("-l");
            cmdArray.add(listFile.toOSString());
        }

        cmdArray.add("-o");
        cmdArray.add(output.toOSString());

        var options = ProjectPropertyHelper.getOptions(settings).trim();
        if (!options.isEmpty()) {
            cmdArray.add(options);
        }

        return cmdArray.toArray(new String[0]);
    }

    /**
     * Class for visiting all resources when a incremental build is initiated.
     * 
     * @author andre
     * @since 25.11.2005
     */
    private class MyIncrementalBuildVisitor implements IResourceDeltaVisitor {

        boolean hasChanged;

        public boolean visit(IResourceDelta delta) throws CoreException {
            int deltaKind = delta.getKind();

            if ((deltaKind == IResourceDelta.ADDED)
                    || (deltaKind == IResourceDelta.CHANGED)) {
                IResource resource = delta.getResource();
                int resourceType = resource.getType();

                if (resourceType == IResource.FILE) {
                    hasChanged = true;
                    return false;
                } else if (resourceType == IResource.PROJECT) {
                    return resource.getProject().hasNature(Constants.NATURE_ID);
                } else if (resourceType == IResource.FOLDER) {
                    return true;
                }
            }

            return false;
        }
    }
}
