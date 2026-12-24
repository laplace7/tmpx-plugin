package at.laplace.tmpxplugin.ui.debug;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarkerDelta;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.Status;
import org.eclipse.debug.core.DebugEvent;
import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.IBreakpointListener;
import org.eclipse.debug.core.IBreakpointManager;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.model.IBreakpoint;
import org.eclipse.debug.core.model.IDebugTarget;
import org.eclipse.debug.core.model.ILineBreakpoint;
import org.eclipse.debug.core.model.IMemoryBlock;
import org.eclipse.debug.core.model.IMemoryBlockExtension;
import org.eclipse.debug.core.model.IMemoryBlockRetrievalExtension;
import org.eclipse.debug.core.model.IProcess;
import org.eclipse.debug.core.model.IThread;

import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.ui.debug.ViceBinaryMonitorClient.CpuRegisters;
import at.laplace.tmpxplugin.ui.launch.LaunchConfigUtils;

public class ViceDebugTarget extends ViceDebugElement
        implements IDebugTarget, IBreakpointListener, IMemoryBlockRetrievalExtension {
    
    // label
    // label2[]
    // label2[size]
    private static final Pattern EXPR_AND_SIZE_PATTERN = Pattern.compile("^([\\$%A-Za-z0-9._]+)(?:\\[([\\$%A-Za-z0-9.]+)\\])?$");
    
    private final ILaunch launch;
    private final IProcess process;
    private final ViceBinaryMonitorClient client;
    private final ListingSourceMap sourceMap;
    private final ViceThread mainThread;
    
    private boolean projectInit;
    private IProject project;


    // Maps Eclipse-Breakpoints to VICE-Checkpoint-IDs
    private final Map<IBreakpoint, List<Integer>> breakpointCheckpoints = new ConcurrentHashMap<>();
    private final Map<Integer, IBreakpoint> addressToBreakpoint = new ConcurrentHashMap<>();
    private final List<ViceMemoryBlock> memoryBlocks = new CopyOnWriteArrayList<>();
    
    private boolean suspended = true;
    private boolean terminated = false;
    private CpuRegisters cachedRegisters = new CpuRegisters(0, 0, 0, 0, 0xFF,
            0);

    public ViceDebugTarget(ILaunch launch, IProcess process,
            ViceBinaryMonitorClient client, ListingSourceMap sourceMap) {
        super(null);
        this.launch = launch;
        this.process = process;
        this.client = client;
        this.sourceMap = sourceMap;
        this.mainThread = new ViceThread(this);

        client.setOnStoppedListener(this::handleViceStopped);
        client.setOnResumedListener(this::handleViceResumed);

        IBreakpointManager bpManager = DebugPlugin.getDefault()
                .getBreakpointManager();
        bpManager.addBreakpointListener(this);
        for (IBreakpoint bp : bpManager.getBreakpoints(Constants.DEBUG_MODEL_ID)) {
            breakpointAdded(bp);
        }

        fireCreationEvent();
        mainThread.fireCreationEvent();
    }
    
    private void handleViceStopped(int pc) {
        // System.out.format("handle stopped %04X%n", pc);
        if (terminated) {
            return; // Prevents 'Widget is disposed' after termination of debug session!
        }

        this.suspended = true;
        boolean wasStepping = mainThread.isStepping();
        mainThread.setStepping(false);

        int detail = wasStepping ? DebugEvent.STEP_END : DebugEvent.BREAKPOINT;

        memoryBlocks.forEach(ViceMemoryBlock::refresh);

        client.getRegisters().thenAccept(regs -> {
            if (terminated) return;
            this.cachedRegisters = new CpuRegisters(pc, regs.a(), regs.x(), regs.y(), regs.sp(), regs.sr());
            mainThread.updateTopFrame();
            mainThread.fireSuspendEvent(detail);
            mainThread.getTopFrameInternal().fireChangeEvent(DebugEvent.CONTENT);
        });
        
    }

    private void handleViceResumed() {
        if (terminated) {
            return;
        }
        this.suspended = false;
        // NUR wenn nicht ohnehin schon durch stepInto/stepOver ein RESUME gefeuert wurde:
        if (!mainThread.isStepping()) {
            mainThread.fireResumeEvent(DebugEvent.CLIENT_REQUEST);
        }
    }
    
    // --- Getter für Thread & StackFrame ---

    public ViceBinaryMonitorClient getClient() {
        return client;
    }

    public ListingSourceMap getSourceMap() {
        return sourceMap;
    }

    public CpuRegisters getCachedRegisters() {
        return cachedRegisters;
    }

    @Override
    public IDebugTarget getDebugTarget() {
        return this;
    }

    @Override
    public ILaunch getLaunch() {
        return launch;
    }

    @Override
    public IProcess getProcess() {
        return process;
    }

    @Override
    public String getName() {
        return "VICE C64 (6502 CPU)";
    }

    @Override
    public IThread[] getThreads() {
        return terminated ? new IThread[0] : new IThread[] { mainThread };
    }

    @Override
    public boolean hasThreads() {
        return !terminated;
    }

    // --- Execution Control (Suspend / Resume / Terminate) ---

    @Override
    public boolean canResume() {
        return !terminated && suspended;
    }

    @Override
    public boolean canSuspend() {
        return !terminated && !suspended;
    }

    @Override
    public boolean isSuspended() {
        return suspended;
    }

    @Override
    public void resume() throws DebugException {
        mainThread.resetTopFrame();
        client.resume();
    }

    @Override
    public void suspend() throws DebugException {
        client.suspend();
    }

    @Override
    public boolean canTerminate() {
        return !terminated;
    }

    @Override
    public boolean isTerminated() {
        return terminated;
    }

    @Override
    public void terminate() throws DebugException {
        if (terminated)
            return;
        terminated = true;
        suspended = false;
        DebugPlugin.getDefault().getBreakpointManager()
                .removeBreakpointListener(this);
        client.sendCommand(ViceBinaryMonitorClient.CMD_QUIT, new byte[0]);
        client.close();
        if (process != null && process.canTerminate()) {
            process.terminate();
        }
        mainThread.fireTerminateEvent();
        fireTerminateEvent();
    }

    // --- Breakpoint Synchronization (Editor <-> VICE) ---

    @Override
    public boolean supportsBreakpoint(IBreakpoint breakpoint) {
        return Constants.DEBUG_MODEL_ID.equals(breakpoint.getModelIdentifier());
    }

    @Override
    public void breakpointAdded(IBreakpoint breakpoint) {
        if (!supportsBreakpoint(breakpoint) || !(breakpoint instanceof ILineBreakpoint lineBp)) {
            return;
        }
        try {
            if (!lineBp.isEnabled()) return;
            if (lineBp.getMarker().getResource() instanceof IFile file) {
                int line = lineBp.getLineNumber();
                List<Integer> addresses = sourceMap.getAddressesForLine(file, line);

                if (!addresses.isEmpty()) {
                    int entryAddress = addresses.get(0);
                    addressToBreakpoint.put(entryAddress, breakpoint);

                    List<Integer> createdIds = Collections.synchronizedList(new ArrayList<>());
                    breakpointCheckpoints.put(breakpoint, createdIds);

                    client.setExecutionBreakpoint(entryAddress).thenAccept(createdIds::add);
                }
            }
        } catch (CoreException ignored) {
        }
    }

    @Override
    public void breakpointRemoved(IBreakpoint breakpoint, IMarkerDelta delta) {
        addressToBreakpoint.values().removeIf(bp -> bp.equals(breakpoint));
        List<Integer> ids = breakpointCheckpoints.remove(breakpoint);
        if (ids != null) {
            for (int cpId : ids) {
                client.deleteBreakpoint(cpId);
            }
        }
    }

    public IBreakpoint getBreakpointAtCurrentPc() {
        return addressToBreakpoint.get(cachedRegisters.pc());
    }

    @Override
    public void breakpointChanged(IBreakpoint breakpoint, IMarkerDelta delta) {
        breakpointRemoved(breakpoint, delta);
        breakpointAdded(breakpoint);
    }

    @Override
    public boolean canDisconnect() {
        return false;
    }

    @Override
    public void disconnect() {
    }

    @Override
    public boolean isDisconnected() {
        return !client.isRunning();
    }

    @Override
    public boolean supportsStorageRetrieval() {
        return true;
    }

    @Override
    public IMemoryBlock getMemoryBlock(long startAddress, long length) {
        var exprresion = "$%04X[%d]".formatted(startAddress, length);
        ViceMemoryBlock block = new ViceMemoryBlock(this, exprresion, startAddress, length);
        memoryBlocks.add(block);
        block.refresh();
        return block;
    }

    @Override
    public IMemoryBlockExtension getExtendedMemoryBlock(String expression,
            Object context) throws DebugException {
        var parts = extractExpressionAndSize(expression);
        if (parts.length == 0) {
            throw new DebugException(Status.error("Missing expression"));
        }
        var start = parts[0];
        var startAddress = evaluate(parts[0]);
        if (startAddress == null) {
            throw new DebugException(Status.error("Invalid number or symbol does not exist: '%s'".formatted(start)));
        }
        int size = 1;
        if (parts.length > 1) {
            var length = parts[1];
            var value = evaluate(length);
            if (value == null) {
                throw new DebugException(Status.error("Invalid number or symbol does not exist: '%s'".formatted(length)));                
            }
            size = value;
        }
        var block = new ViceMemoryBlock(this, expression, startAddress, size);
        memoryBlocks.add(block);
        block.refresh();
        return block;
    }

    public void removeMemoryBlock(ViceMemoryBlock viceMemoryBlock) {
        memoryBlocks.remove(viceMemoryBlock);
    }

    // label optionally followed by ":" size or "[" size "]"
    private String[] extractExpressionAndSize(String input) {
        if (input.contains(":")) {
            return input.split(":");
        }
        var matcher = EXPR_AND_SIZE_PATTERN.matcher(input.trim());
        if (matcher.matches()) {
            var expr = matcher.group(1);
            if (expr == null) {
                return new String[] { input };
            }
            var size = matcher.group(2);
            if (size == null) {
                return new String[] { expr };
            }
            return new String[] { expr, size };
        }
        return new String[] { input };
    }
    
    public Integer evaluate(String expression) {
        var symbol = findSymbol(expression);
        if (symbol != null) {
            return symbol.value();
        }
        try {
            return ExpressionParser.valueOf(expression);
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    public IProject getProject() {
        if (projectInit) {
            return project;
        }
        
        var launch = getLaunch();
        var config = launch.getLaunchConfiguration();
        if (config == null) {
            return null;
        }
        
        projectInit = true;
        try {
            var file = LaunchConfigUtils.getFile(config, Constants.LAUNCH_FILE);
            project = file.getProject();
        } catch (CoreException e) {
            // ignored
        }
        return project;
    }

}
