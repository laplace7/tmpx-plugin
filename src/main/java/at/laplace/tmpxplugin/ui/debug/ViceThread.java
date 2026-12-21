package at.laplace.tmpxplugin.ui.debug;

import java.util.OptionalInt;

import org.eclipse.debug.core.DebugEvent;
import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.model.IBreakpoint;
import org.eclipse.debug.core.model.IStackFrame;
import org.eclipse.debug.core.model.IThread;

public class ViceThread extends ViceDebugElement implements IThread {

    private boolean stepping = false;
    private boolean macroExpansionView = false;
    private ViceStackFrame topFrame;

    public ViceThread(ViceDebugTarget target) {
        super(target);
        this.topFrame = new ViceStackFrame(target, this);
    }

    public boolean isStepping() {
        return stepping;
    }

    public void setStepping(boolean stepping) {
        this.stepping = stepping;
    }

    public boolean isMacroExpansionView() {
        return macroExpansionView;
    }

    public void updateTopFrame() {
        int pc = target.getCachedRegisters().pc();
        if (!target.getSourceMap().isInsideMacro(pc)) {
            macroExpansionView = false;
        }
        topFrame.updateFromRegisters(target.getCachedRegisters(), macroExpansionView);
    }

    public void resetTopFrame() {
        macroExpansionView = false;
    }

    public ViceStackFrame getTopFrameInternal() {
        return topFrame;
    }

    @Override
    public IStackFrame[] getStackFrames() throws DebugException {
        return target.isSuspended() ? new IStackFrame[] { topFrame } : new IStackFrame[0];
    }

    @Override
    public boolean hasStackFrames() throws DebugException {
        return target.isSuspended();
    }

    @Override
    public IStackFrame getTopStackFrame() throws DebugException {
        return target.isSuspended() ? topFrame : null;
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    public String getName() {
        return "6502 Main Thread";
    }

    @Override
    public IBreakpoint[] getBreakpoints() {
        IBreakpoint bp = target.getBreakpointAtCurrentPc();
        return bp != null ? new IBreakpoint[] { bp } : new IBreakpoint[0];
    }

    @Override
    public boolean canResume() {
        return target.canResume();
    }

    @Override
    public boolean canSuspend() {
        return target.canSuspend();
    }

    @Override
    public boolean isSuspended() {
        return target.isSuspended();
    }

    @Override
    public void resume() throws DebugException {
        target.resume();
    }

    @Override
    public void suspend() throws DebugException {
        target.suspend();
    }

    @Override
    public boolean canStepInto() {
        return isSuspended();
    }

    @Override
    public boolean canStepOver() {
        return isSuspended();
    }

    @Override
    public boolean canStepReturn() {
        return isSuspended();
    }

    @Override
    public void stepInto() throws DebugException {
        int pc = target.getCachedRegisters().pc();
        // Enter macro-call-site only
        if (!macroExpansionView && target.getSourceMap().getMacroStepOverTarget(pc).isPresent()) {
            macroExpansionView = true;
            updateTopFrame();
            fireSuspendEvent(DebugEvent.STEP_END);
            topFrame.fireChangeEvent(DebugEvent.CONTENT);
            return;
        }
        stepping = true;
        fireResumeEvent(DebugEvent.STEP_INTO);
        target.getClient().step(false);
    }

    @Override
    public void stepOver() throws DebugException {
        int pc = target.getCachedRegisters().pc();
        // Step over macro
        if (!macroExpansionView) {
            OptionalInt afterMacro = target.getSourceMap().getMacroStepOverTarget(pc);
            if (afterMacro.isPresent()) {
                stepping = true;
                fireResumeEvent(DebugEvent.STEP_OVER);
                target.getClient()
                        .setTemporaryExecutionBreakpoint(afterMacro.getAsInt());
                        // .thenRun(() -> target.getClient().resume());
                return;
            }
        }
        stepping = true;
        fireResumeEvent(DebugEvent.STEP_OVER);
        target.getClient().step(true);
    }

    @Override
    public void stepReturn() throws DebugException {
        int pc = target.getCachedRegisters().pc();
        OptionalInt afterMacro = target.getSourceMap().getMacroEndTarget(pc);
        if (afterMacro.isPresent()) {
            macroExpansionView = false;
            stepping = true;
            fireResumeEvent(DebugEvent.STEP_RETURN);
            target.getClient()
                    .setTemporaryExecutionBreakpoint(afterMacro.getAsInt());
                    // .thenRun(() -> target.getClient().resume());
            return;
        }
        stepping = true;
        fireResumeEvent(DebugEvent.STEP_RETURN);
        target.getClient().stepReturn();
    }

    @Override
    public boolean canTerminate() {
        return target.canTerminate();
    }

    @Override
    public boolean isTerminated() {
        return target.isTerminated();
    }

    @Override
    public void terminate() throws DebugException {
        target.terminate();
    }
}