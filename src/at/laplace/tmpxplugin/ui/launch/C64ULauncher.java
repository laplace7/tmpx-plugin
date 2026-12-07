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

import java.io.File;
import java.net.URI;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.model.IProcess;
import org.eclipse.debug.core.model.IStreamsProxy;
import org.eclipse.debug.core.model.LaunchConfigurationDelegate;
import org.eclipse.jface.preference.IPreferenceStore;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;

/**
 * Send executable files to C64 Ultimate.
 */
public class C64ULauncher extends LaunchConfigurationDelegate {

    /**
     * {@inheritDoc}
     */
    public void launch(ILaunchConfiguration configuration, String mode,
            ILaunch launch, IProgressMonitor monitor) throws CoreException {

        int exitCode = 0;
        String label = "";
        try {
            monitor.beginTask("Starting program on C64 Ultimate", 100);

            IPreferenceStore store = Activator.getDefault().getPreferenceStore();
            var host = store.getString(Constants.PREFERENCES_C64U_HOST);            
            host = configuration.getAttribute(Constants.LAUNCH_HOST, host);
            var request = "http://%s/v1/runners:run_prg".formatted(host);
            label = "POST " + request;
            var uri = new URI(request);
            var launchFile = configuration.getAttribute(Constants.LAUNCH_FILE, "");
            var resource = ResourcesPlugin.getWorkspace().getRoot().findMember(launchFile);
            var file = new File(launchFile);
            if (file.exists() && file.isFile()) {
                var uploader = new BinaryUploader();
                uploader.postBinaryFile(uri, file.toPath());
                label += " success!";
            } else if (resource instanceof IFile workspaceFile) {
                var uploader = new BinaryUploader();
                var location = workspaceFile.getLocation();
                uploader.postBinaryFile(uri, location.toPath());
                label += " success!";
            } else {
                label = "File not found " + launchFile;
            }
        } catch (Exception e) {
            exitCode = 2;
            label += " failed!";
        } finally {
            launch.addProcess(new VoidProcess(launch, exitCode, label));
            monitor.done();
        }

    }

    private class VoidProcess implements IProcess {

        final ILaunch launch;
        final int exitCode;
        final String label;
        
        public VoidProcess(ILaunch launch, int exitCode, String label) {
            this.launch = launch;
            this.exitCode = exitCode;
            this.label = label;
        }
        
        @Override
        public <T> T getAdapter(Class<T> adapter) {
            return null;
        }

        @Override
        public boolean canTerminate() {
            return true;
        }

        @Override
        public boolean isTerminated() {
            return true;
        }

        @Override
        public void terminate() throws DebugException {
        }

        @Override
        public String getLabel() {
            return label;
        }

        @Override
        public ILaunch getLaunch() {
            return launch;
        }

        @Override
        public IStreamsProxy getStreamsProxy() {
            return null;
        }

        @Override
        public void setAttribute(String key, String value) {
        }

        @Override
        public String getAttribute(String key) {
            return null;
        }

        @Override
        public int getExitValue() throws DebugException {
            return exitCode;
        }
        
    }
    
}
