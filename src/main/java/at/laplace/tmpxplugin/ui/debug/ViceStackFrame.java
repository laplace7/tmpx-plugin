package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.model.IRegisterGroup;
import org.eclipse.debug.core.model.IStackFrame;
import org.eclipse.debug.core.model.IThread;
import org.eclipse.debug.core.model.IVariable;

import at.laplace.tmpxplugin.ui.debug.ListingSourceMap.SourceLocation;
import at.laplace.tmpxplugin.ui.debug.ViceBinaryMonitorClient.CpuRegisters;

public class ViceStackFrame extends ViceDebugElement implements IStackFrame {

    private final ViceThread thread;
    private SourceLocation sourceLocation;
    private final ViceRegisterVariable regPc;
    private final ViceRegisterVariable regSr;
    private final ViceRegisterVariable regA;
    private final ViceRegisterVariable regX;
    private final ViceRegisterVariable regY;
    private final ViceRegisterVariable regSp;
    private final IVariable[] variables;
    private final ViceRegisterGroup registerGroup;
    private final IRegisterGroup[] groups;
    private int pc;
    
    public ViceStackFrame(ViceDebugTarget target, ViceThread thread) {
        super(target);
        
        this.thread = thread;
        
        this.regPc = new ViceRegisterVariable(target, "PC");
        this.regSr = new ViceRegisterVariable(target, "SR");
        this.regA  = new ViceRegisterVariable(target, "AC");
        this.regX  = new ViceRegisterVariable(target, "XR");
        this.regY  = new ViceRegisterVariable(target, "YR");
        this.regSp = new ViceRegisterVariable(target, "SP");
        this.variables = new IVariable[] { regPc, regSr, regA, regX, regY, regSp };
        var registers = target.getCachedRegisters();
        
        registerGroup = new ViceRegisterGroup(target, regPc, regA, regX, regY, regSp, regSr);
        groups = new IRegisterGroup[] { registerGroup };
        
        this.sourceLocation = target.getSourceMap().getLocationForAddress(registers.pc());
        
        updateRegisters(registers);
    }

    private void updateRegisters(CpuRegisters registers) {
        regPc.setValueString(String.format("$%04X (%d)", registers.pc(), registers.pc()));
        regA.setValueString(String.format("$%02X (%d)", registers.a(), registers.a()));
        regX.setValueString(String.format("$%02X (%d)", registers.x(), registers.x()));
        regY.setValueString(String.format("$%02X (%d)", registers.y(), registers.y()));
        regSp.setValueString(String.format("$01%02X", registers.sp()));
        regSr.setValueString(formatStatusFlags(registers.sr()));        
    }
    
    private String formatStatusFlags(int sr) {
        return String.format("$%02X [%c%c-%c%c%c%c%c]", sr,
                (sr & 0x80) != 0 ? 'N' : 'n', // Negative
                (sr & 0x40) != 0 ? 'V' : 'v', // Overflow
                (sr & 0x10) != 0 ? 'B' : 'b', // Break
                (sr & 0x08) != 0 ? 'D' : 'd', // Decimal
                (sr & 0x04) != 0 ? 'I' : 'i', // Interrupt Disable
                (sr & 0x02) != 0 ? 'Z' : 'z', // Zero
                (sr & 0x01) != 0 ? 'C' : 'c'  // Carry
        );
    }
    public void updateFromRegisters(CpuRegisters regs, boolean macroExpansionView) {
        this.pc = regs.pc();
        ListingSourceMap map = target.getSourceMap();
        if (macroExpansionView) {
            SourceLocation exp = map.getExpansionLocationForAddress(pc);
            this.sourceLocation = (exp != null) ? exp : map.getLocationForAddress(pc);
        } else {
            this.sourceLocation = map.getLocationForAddress(pc);
        }
        updateRegisters(regs);
    }

    @Override
    public IThread getThread() {
        return thread;
    }

    @Override
    public String getName() {
        if (sourceLocation == null) {
            return String.format("ROM / Unmapped $%04X", pc);
        }
        return String.format("%s [line: %d] ($%04X)",
                sourceLocation.file().getName(), sourceLocation.lineNumber(), pc);        
    }

    @Override
    public int getLineNumber() {
        return sourceLocation != null ? sourceLocation.lineNumber() : -1;
    }

    public SourceLocation getSourceLocation() {
        return sourceLocation;
    }

    @Override
    public int getCharStart() {
        return -1;
    }

    @Override
    public int getCharEnd() {
        return -1;
    }

    @Override
    public IVariable[] getVariables() {
        return variables;
    }

    @Override
    public boolean hasVariables() {
        return true;
    }

    @Override
    public IRegisterGroup[] getRegisterGroups() {
        return groups;
    }

    @Override
    public boolean hasRegisterGroups() {
        return true;
    }

    // --- Delegation an Thread ---
    @Override
    public boolean canStepInto() {
        return thread.canStepInto();
    }

    @Override
    public boolean canStepOver() {
        return thread.canStepOver();
    }

    @Override
    public boolean canStepReturn() {
        return thread.canStepReturn();
    }

    @Override
    public boolean isStepping() {
        return thread.isStepping();
    }

    @Override
    public void stepInto() throws DebugException {
        thread.stepInto();
    }

    @Override
    public void stepOver() throws DebugException {
        thread.stepOver();
    }

    @Override
    public void stepReturn() throws DebugException {
        thread.stepReturn();
    }

    @Override
    public boolean canResume() {
        return thread.canResume();
    }

    @Override
    public boolean canSuspend() {
        return thread.canSuspend();
    }

    @Override
    public boolean isSuspended() {
        return thread.isSuspended();
    }

    @Override
    public void resume() throws DebugException {
        thread.resume();
    }

    @Override
    public void suspend() throws DebugException {
        thread.suspend();
    }

    @Override
    public boolean canTerminate() {
        return thread.canTerminate();
    }

    @Override
    public boolean isTerminated() {
        return thread.isTerminated();
    }

    @Override
    public void terminate() throws DebugException {
        thread.terminate();
    }

}
