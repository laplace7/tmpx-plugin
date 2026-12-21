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

import static at.laplace.tmpxplugin.ui.properties.ProjectPropertyHelper.makeAbsolute;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.OperationCanceledException;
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
import at.laplace.tmpxplugin.Directives;
import at.laplace.tmpxplugin.scanner.ITokenFactory;
import at.laplace.tmpxplugin.scanner.ReuseTokenFactory;
import at.laplace.tmpxplugin.scanner.StringScanner;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.scanner.Token;
import at.laplace.tmpxplugin.scanner.TokenType;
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

        String launchWorkingDirectory = configuration
                .getAttribute(Constants.LAUNCH_WORKING_DIRECTORY, "");
        if (launchWorkingDirectory == null
                || (launchWorkingDirectory = launchWorkingDirectory.trim())
                        .isEmpty()) {
            IStatus status = Status.error("Working directory not set!");
            throw new CoreException(status);
        }

        var file = getLaunchFile(configuration);
        if (!file.canRead()) {
            IStatus status = Status
                    .error("Launch file is not readable: " + file.getName());
            throw new CoreException(status);
        }

        List<String> cmds = new ArrayList<String>();
        cmds.add(debugger.trim());

        if (ILaunchManager.DEBUG_MODE.equals(mode)) {
            File configFile = new File(launchWorkingDirectory,
                    "moncommands.vice");
            if (writeMonitorCommands(configFile, mode, file, monitor)) {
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
            process = Runtime.getRuntime().exec(commandArray, null,
                    new File(launchWorkingDirectory));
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
        var launchFile = configuration.getAttribute(Constants.LAUNCH_FILE, "");
        var resource = ResourcesPlugin.getWorkspace().getRoot().findMember(launchFile);
        var file = new File(launchFile);
        if (!file.canRead() && resource instanceof IFile workspaceFile) {
            var location = workspaceFile.getLocation();
            file = location.toFile();
        }      
        return file;
    }
    
    private void launchInDebugMode(String viceExe, 
            ILaunchConfiguration configuration, String mode,
            ILaunch launch, IProgressMonitor monitor)
            throws CoreException {
        try {
            var prgFile = getLaunchFile(configuration);
            if (!(findListFile(prgFile) instanceof IFile lstFile)) {
                IStatus status = Status
                        .error(".lst-file not found for program: " + prgFile.getName());
                throw new CoreException(status);                
            }
            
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
            sourceMap.parse(lstFile, rootAsmFile, macrosByName);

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
    
    private static IResource findListFile(File launchFile) {
        var program = ASMUtils.findFile(launchFile);
        if (program == null || program.getParent() == null) {
            return null;
        }

        var project = program.getProject();
        var listFile = ProjectPropertyHelper
                .getListFile(ProjectPropertyHelper.getStore(project));
        if (listFile.isEmpty()) {
            return null;
        }

        return program.getParent().findMember(listFile);
    }
    
    private static IFile findMainAsmFile(File launchFile) {
        var program = ASMUtils.findFile(launchFile);
        if (program == null || program.getParent() == null) {
            return null;
        }

        var project = program.getProject();
        var store = ProjectPropertyHelper.getStore(project);
        var sourceDir = ProjectPropertyHelper.getSourceDir(store);
        var input = ProjectPropertyHelper.getInput(store);
        var file = new File(makeAbsolute(project, sourceDir, input));
        return ASMUtils.findFile(file);
    }

    
    private static boolean writeMonitorCommands(File file, String mode,
            File launchFile, IProgressMonitor monitor) {
        var listResource = findListFile(launchFile);
        if (listResource == null || !(listResource instanceof IFile input)) {
            return false;
        }

        var scanner = new StringScanner();
        ITokenFactory<Token> tokenFactory = new ReuseTokenFactory();
        var tokenizer = new TmpScanner<Token>(tokenFactory);
        Supplier<Token> nextToken = () -> tokenizer.scanSymbolFile(scanner);
        var scope = new ScanScope();

        try (var inputStreamReader = new InputStreamReader(
                input.getContents(true));
                var reader = new BufferedReader(inputStreamReader, 8192)) {
            String line;
            while ((line = reader.readLine()) != null) {

                if (monitor.isCanceled())
                    throw new OperationCanceledException();

                if (line.isEmpty()) {
                    continue;
                }

                scanner.setLine(line);
                scanLine(scope, nextToken);
            }
        } catch (CoreException e) {
            Activator.getDefault().getLog().log(new Status(Status.INFO,
                    Constants.PLUGIN_ID, "Error" + e.getMessage()));
            return false;
        } catch (IOException e) {
            Activator.getDefault().getLog().log(new Status(Status.INFO,
                    Constants.PLUGIN_ID, "Error" + e.getMessage()));
            return false;
        }

        try (var fileWriter = new FileWriter(file);
                var writer = new BufferedWriter(fileWriter)) {

            for (var constant : scope.constants) {
                writer.write("al %s .%s%n".formatted(constant.value, constant.name));
            }
            
            for (var label : scope.labels) {
                if (!isValidAddress(label.value)) {
                    continue;
                }
                writer.write("al $%s .%s%n".formatted(label.value, label.name));
                
                if (label.name.startsWith(BREAKPOINT_LABEL)) {
                    writer.write("break .%s%n".formatted(label.name));
                }
            }
            
            writer.flush();
            return true;
        } catch (IOException e) {
            Activator.getDefault().getLog().log(new Status(Status.INFO,
                    Constants.PLUGIN_ID, "Error" + e.getMessage()));
            return false;
        }
    }

    private static boolean isValidAddress(String value) {
        return value.chars().allMatch(d -> TmpScanner.isHexDigit(d));
    }

    private record Label(String name, String value) {
    }

    private static class ScanScope {
        // local scopes are between: .block ... .bend and .macro ... .endm
        boolean global = true;
        List<String> pendingLabels = new ArrayList<String>();
        List<Label> labels = new ArrayList<Label>();
        List<Label> constants = new ArrayList<Label>();
    }

    private static boolean beginLocalScope(Token token) {
        return token.type == TokenType.DIRECTIVE
                && (Directives.BLOCK.equals(token.text) || Directives.MACRO.equals(token.text));
    }

    private static boolean endLocalScope(Token token) {
        return token.type == TokenType.DIRECTIVE
                && (Directives.BEND.equals(token.text) || Directives.ENDM.equals(token.text));
    }

    private static void scanLine(ScanScope scope, Supplier<Token> nextToken) {
        var token = nextToken.get();
        if (token.type != TokenType.LINE_NUMBER) {
            return;
        }

        token = nextToken.get();
        if (token.type != TokenType.ADDRESS) {
            return;
        }
        var address = token.text;

        for (int i = 0; i < 4; i++) {
            token = nextToken.get();
            if (token.type != TokenType.VALUE) {
                return;
            }
        }
        token = nextToken.get();

        String label = null;
        if (token.type == TokenType.LABEL) {
            label = token.text;
            // consume the "label" token
            token = nextToken.get();
        }

        // Two cases:
        // 1) skip the white spaces after the label
        // 2) the line starts with white spaces, skip them
        if (token.type == TokenType.WHITESPACE) {
            token = nextToken.get();
        }

        if (label != null) {
            // collect global and local labels
            var assignment = addLabel(scope, label, token, nextToken);
            if (assignment && scope.global) {
                // collect only global assignments
                addAssignment(scope, label, token, nextToken);
            }
        }
        if (!address.isEmpty()) {
            for (var candidate : scope.pendingLabels) {
                scope.labels.add(new Label(candidate, address));
            }
            scope.pendingLabels.clear();
        }

        if (beginLocalScope(token)) {
            scope.global = false;
        } else if (endLocalScope(token)) {
            scope.global = true;
        }
    }

    private static boolean addLabel(ScanScope scope, String label, Token token, Supplier<Token> nextToken) {
        // label
        // label = value
        // label .macro or .segment
        boolean assignment = false;
        if (token.type == TokenType.DIRECTIVE) {
            switch (token.text) {
            case ".macro":
            case ".segment":
                // ignored
                break;
            case ".var":
                assignment = true;
                break;
            case ".include":
                scope.pendingLabels.add(label);
                break;
            default:
                scope.pendingLabels.add(label);
            }
        } else if (token.type == TokenType.OPERATOR && token.text.equals("=")) {
            assignment = true;
        } else {
            scope.pendingLabels.add(label);
        }
        return assignment;
    }
    
    private static void addAssignment(ScanScope scope, String label, Token token, Supplier<Token> nextToken) {
        // label = value or label .var value
        token = nextToken.get();
        if (token.type == TokenType.WHITESPACE) {
            token = nextToken.get();
        }
        if (token.type != TokenType.CONSTANT) {
            return;
        }
        String value = token.text;
        // we handle simple assignments only, no binary/unary expressions!
        token = nextToken.get();
        if (token.type == TokenType.WHITESPACE) {
            token = nextToken.get();
        }
        if (token.type == TokenType.EOS || token.type == TokenType.COMMENT) {
            scope.constants.add(new Label(label, value));
        }        
        
    }

}
