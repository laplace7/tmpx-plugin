package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.model.IDebugTarget;
import org.eclipse.debug.core.model.IRegister;
import org.eclipse.debug.core.model.IRegisterGroup;
import org.eclipse.debug.core.model.IValue;
import org.eclipse.debug.core.model.IVariable;

import at.laplace.tmpxplugin.Constants;

public class ViceRegisterVariable extends ViceDebugElement
        implements IVariable, IRegister {

    private final class Value implements IValue {

        private Value() {
        }

        @Override
        public String getReferenceTypeName() {
            return "Register";
        }

        @Override
        public String getValueString() {
            return valueString;
        }

        @Override
        public boolean isAllocated() {
            return true;
        }

        @Override
        public IVariable[] getVariables() {
            return new IVariable[0];
        }

        @Override
        public boolean hasVariables() {
            return false;
        }

        @Override
        public String getModelIdentifier() {
            return Constants.DEBUG_MODEL_ID;
        }

        @Override
        public IDebugTarget getDebugTarget() {
            return target;
        }

        @Override
        public ILaunch getLaunch() {
            return target.getLaunch();
        }

        @Override
        public <T> T getAdapter(Class<T> adapter) {
            return null;
        }
    }

    private final String name;
    private String valueString;
    private final IValue value;
    private ViceRegisterGroup registerGroup;

    public ViceRegisterVariable(ViceDebugTarget target, String name) {
        super(target);
        this.name = name;
        this.valueString = "";
        this.value = new Value();
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getReferenceTypeName() {
        return "6502 Register";
    }

    @Override
    public boolean hasValueChanged() {
        return false;
    }

    public void setValueString(String valueString) {
        this.valueString = valueString;
    }

    @Override
    public void setValue(String expression) {
    }

    @Override
    public void setValue(IValue value) {
    }

    @Override
    public boolean supportsValueModification() {
        return false;
    }

    @Override
    public boolean verifyValue(String expression) {
        return false;
    }

    @Override
    public boolean verifyValue(IValue value) {
        return false;
    }

    @Override
    public IValue getValue() {
        return value;
    }

    public void setRegisterGroup(ViceRegisterGroup registerGroup) {
        this.registerGroup = registerGroup;
    }

    @Override
    public IRegisterGroup getRegisterGroup() throws DebugException {
        return registerGroup;
    }

}
