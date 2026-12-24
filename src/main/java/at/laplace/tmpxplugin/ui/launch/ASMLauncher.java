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

import static at.laplace.tmpxplugin.ASMUtils.toFile;
import static at.laplace.tmpxplugin.ui.launch.LaunchConfigUtils.getFile;
import static at.laplace.tmpxplugin.ui.launch.LaunchConfigUtils.getFolder;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.debug.core.model.IProcess;
import org.eclipse.debug.core.model.LaunchConfigurationDelegate;
import org.eclipse.jface.preference.IPreferenceStore;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.symbols.DebugSymbols;
import at.laplace.tmpxplugin.symbols.ProjectSourceFilter;
import at.laplace.tmpxplugin.symbols.SymbolKind;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.ui.debug.ListingSourceMap;
import at.laplace.tmpxplugin.ui.debug.ViceBinaryMonitorClient;
import at.laplace.tmpxplugin.ui.debug.ViceDebugTarget;
import at.laplace.tmpxplugin.ui.debug.ViceSourceLookupDirector;
import at.laplace.tmpxplugin.ui.properties.ProjectPropertyHelper;

/**
 * Launcher for executable files.
 * 
 * @author Andy Reek
 * @since 13.02.2006
 */
public class ASMLauncher extends LaunchConfigurationDelegate {

    private static final String BREAKPOINT_LABEL = "breakpoint";

    /**
     * {@inheritDoc}
     */
    public void launch(ILaunchConfiguration configuration, String mode,
            ILaunch launch, IProgressMonitor monitor) throws CoreException {
        
        IPreferenceStore store = Activator.getDefault().getPreferenceStore();
        String debugger = store.getString(Constants.PREFERENCES_DEBUGGER_NAME);
        if (debugger == null || debugger.trim().isEmpty()) {
            IStatus status = Status.error("VICE not set!");
            throw new CoreException(status);
        }
        
        if (ILaunchManager.DEBUG_MODE.equals(mode)) {
            IFile listFile = getFile(configuration, Constants.LAUNCH_LIST_FILE);
            var scope = new DebugSymbols().read(listFile, monitor);
            DebugSymbols.replaceSymbols(listFile.getProject(), scope);
        }
        
        boolean useViceMonitor = configuration.getAttribute(Constants.LAUNCH_DEBUG_USE_VICE_MONITOR, false);
        if (useViceMonitor) {
            launchInRunMode(debugger, configuration, mode, launch, monitor);
            return;
        }
        
        if (ILaunchManager.DEBUG_MODE.equals(mode)) {
            launchInDebugMode(debugger, configuration, mode, launch, monitor);
        } else {
            launchInRunMode(debugger, configuration, mode, launch, monitor);
        }
    }
    
    private void launchInRunMode(String debugger, ILaunchConfiguration configuration, String mode,
            ILaunch launch, IProgressMonitor monitor) throws CoreException {

        String params = configuration.getAttribute(Constants.LAUNCH_ARGUMENTS,
                Constants.DEFAULT_LAUNCH_ARGUMENTS);
        if (params == null) {
            params = "";
        }

        File launchWorkingDirectory = getWorkingDir(configuration);
        File file = getLaunchFile(configuration);

        List<String> cmds = new ArrayList<String>();
        cmds.add(debugger.trim());

        if (ILaunchManager.DEBUG_MODE.equals(mode)) {
            IFile listFile = getFile(configuration, Constants.LAUNCH_LIST_FILE); 
            File configFile = new File(launchWorkingDirectory, "moncommands.vice");
            if (writeMonitorCommands(configFile, mode, listFile, monitor)) {
                cmds.add("-moncommands");
                cmds.add(configFile.getAbsolutePath());
            }
        }

        for (String param : params.trim().split("\\n")) {
            param = param.trim();
            if (!param.isEmpty()) {
                cmds.add(param);
            }
        }

        cmds.add(file.getPath());

        Process process = null;
        try {
            var commandArray = cmds.toArray(new String[0]);
            process = Runtime.getRuntime().exec(commandArray, null, launchWorkingDirectory);
        } catch (IOException e) {
            var command = cmds.stream().collect(Collectors.joining(" "));
            IStatus status = Status
                    .error("Error launching command: " + command);
            throw new CoreException(status);
        }

        IProcess eclipseProcess = DebugPlugin.newProcess(launch, process,
                "VICE", new HashMap<>());
        launch.addProcess(eclipseProcess);
    }
    
    private static File getLaunchFile(ILaunchConfiguration configuration) throws CoreException {
        return toFile(getFile(configuration, Constants.LAUNCH_FILE));
    }
    
    private static File getWorkingDir(ILaunchConfiguration configuration) throws CoreException {
        return toFile(getFolder(configuration, Constants.LAUNCH_WORKING_DIRECTORY));        
    }
    
    private void launchInDebugMode(String viceExe, 
            ILaunchConfiguration configuration, String mode,
            ILaunch launch, IProgressMonitor monitor)
            throws CoreException {
        try {
            File prgFile = getLaunchFile(configuration);
            IFile listFile = getFile(configuration, Constants.LAUNCH_LIST_FILE);
            
            IFile rootAsmFile = findMainAsmFile(prgFile);
            if (rootAsmFile == null) {
                IStatus status = Status
                        .error("Input file not found for program: " + prgFile.getName());
                throw new CoreException(status);
            }
            
            IProject project = rootAsmFile.getProject();
            List<SymbolLocation> allSymbols = SymbolTable.getInstance().getProjectSymbols(project, ProjectSourceFilter.of(project));

            Map<String, SymbolLocation> macrosByName = allSymbols.stream()
                    .filter(s -> s.kind() == SymbolKind.MACRO)
                    .collect(Collectors.toMap(SymbolLocation::name, s -> s, (first, second) -> first));

            ListingSourceMap sourceMap = new ListingSourceMap();
            sourceMap.parse(listFile, rootAsmFile, macrosByName);

            int port = findFreePort();
            ProcessBuilder pb = new ProcessBuilder(
                    viceExe,
                    "-autostartprgmode",
                    "1",
                    "-binarymonitor",
                    "-binarymonitoraddress", 
                    "127.0.0.1:" + port
            );
            Process osProcess = pb.start();
            IProcess eclipseProcess = DebugPlugin.newProcess(launch, osProcess, "VICE Emulator");

            ViceBinaryMonitorClient client = connectWithRetry("127.0.0.1", port, 20, 100);

            var sourceLocator = new ViceSourceLookupDirector();
            sourceLocator.initializeParticipants();
            launch.setSourceLocator(sourceLocator);
            ViceDebugTarget target = new ViceDebugTarget(launch, eclipseProcess, client, sourceMap);
            launch.addDebugTarget(target);

            client.autostart(prgFile.getAbsolutePath(), true);

        } catch (Exception e) {
            throw new CoreException(Status.error("Failed to launch VICE in debug mode", e));
        }
    }

    private ViceBinaryMonitorClient connectWithRetry(String host, int port, int maxRetries, int delayMs)
            throws Exception {
        for (int i = 0; i < maxRetries; i++) {
            try {
                return new ViceBinaryMonitorClient(host, port);
            } catch (IOException e) {
                Thread.sleep(delayMs);
            }
        }
        throw new IOException("Could not connect to VICE Binary Monitor on port " + port);
    }

    private int findFreePort() throws IOException {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        }
    }
        
    private static IFile findMainAsmFile(File launchFile) {
        var program = ASMUtils.findFile(launchFile);
        if (program == null || program.getParent() == null) {
            return null;
        }

        var project = program.getProject();
        var store = ProjectPropertyHelper.getStore(project);
        return ProjectPropertyHelper.getInputFile(project, store);
    }

    
    private static boolean writeMonitorCommands(File file, String mode,
            IFile listFile, IProgressMonitor monitor) {
        var scope = new DebugSymbols().read(listFile, monitor);
        if (scope == null) {
            return false;
        }

        boolean result;
        try (var fileWriter = new FileWriter(file);
                var writer = new BufferedWriter(fileWriter)) {

            for (var constant : scope.constants()) {
                writer.write("al %s .%s%n".formatted(constant.value(), constant.name()));
            }
            
            for (var label : scope.labels()) {
                if (!label.valueIsAddress()) {
                    continue;
                }
                writer.write("al $%s .%s%n".formatted(label.value(), label.name()));
                
                if (label.name().startsWith(BREAKPOINT_LABEL)) {
                    writer.write("break .%s%n".formatted(label.name()));
                }
            }
            
            writer.flush();
            result = true;
        } catch (IOException e) {
            Activator.getDefault().getLog().log(new Status(Status.INFO,
                    Constants.PLUGIN_ID, "Error" + e.getMessage()));
            result = false;
        }

        try {
            var resource = ASMUtils.findFile(file, false);
            if (resource != null) {
                resource.refreshLocal(0, monitor);
            }
        } catch (CoreException e) {
            // ignored
        }
        
        return result;
    }

}
