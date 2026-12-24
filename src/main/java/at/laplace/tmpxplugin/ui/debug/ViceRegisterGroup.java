package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.model.IRegister;
import org.eclipse.debug.core.model.IRegisterGroup;

public class ViceRegisterGroup extends ViceDebugElement implements IRegisterGroup {

    private ViceRegisterVariable PC;
    private ViceRegisterVariable A;
    private ViceRegisterVariable X;
    private ViceRegisterVariable Y;
    private ViceRegisterVariable SP;
    private ViceRegisterVariable SR;
    
    public ViceRegisterGroup(ViceDebugTarget target, ViceRegisterVariable regPc, ViceRegisterVariable regA, ViceRegisterVariable regX, ViceRegisterVariable regY, ViceRegisterVariable regSp, ViceRegisterVariable regSr) {
        super(target);
        PC = regPc;
        PC.setRegisterGroup(this);
        A = regA;
        A.setRegisterGroup(this);
        X = regX;
        X.setRegisterGroup(this);
        Y = regY;
        Y.setRegisterGroup(this);
        SP = regSp;
        SP.setRegisterGroup(this);
        SR = regSr;
        SR.setRegisterGroup(this);
    }
    
    @Override
    public String getName() throws DebugException {
        return "6502 Registers";
    }

    @Override
    public IRegister[] getRegisters() throws DebugException {
        return new IRegister[] {PC, SR, A, X, Y, SP};
    }

    @Override
    public boolean hasRegisters() throws DebugException {
        return true;
    }

    @Override
    public String toString() {
        return "6502 Registers";
    }
}
