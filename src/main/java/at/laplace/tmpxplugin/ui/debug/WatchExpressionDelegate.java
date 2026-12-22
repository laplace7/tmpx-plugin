package at.laplace.tmpxplugin.ui.debug;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.model.IDebugElement;
import org.eclipse.debug.core.model.IDebugTarget;
import org.eclipse.debug.core.model.IValue;
import org.eclipse.debug.core.model.IVariable;
import org.eclipse.debug.core.model.IWatchExpressionDelegate;
import org.eclipse.debug.core.model.IWatchExpressionListener;
import org.eclipse.debug.core.model.IWatchExpressionResult;

import at.laplace.tmpxplugin.Constants;

public class WatchExpressionDelegate implements IWatchExpressionDelegate {

    static final Pattern TYPE_AND_SIZE_PATTERN = Pattern
            .compile("^([A-Za-z_][A-Za-z0-9_]*)(?:\\[((\\$|0x)?[0-9a-zA-Z]+)\\])?$");

    @Override
    public void evaluateExpression(String expression, IDebugElement context,
            IWatchExpressionListener listener) {
        if (context instanceof ViceStackFrame stackFrame) {
            System.out.println(expression);
            createResult(expression, stackFrame, listener);
        }
    }

    void createResult(String sourceExpression, ViceStackFrame context,
            IWatchExpressionListener listener) {
        var expression = sourceExpression.trim();

        // expression [ (":"|",") type [ "[" size "]" ] ]
        var parts = expression.split(expression.contains(":") ? ":" : ",");
        expression = parts[0];

        int address;
        try {
            address = parseNumber(expression);
        } catch (NumberFormatException e) {
            listener.watchEvaluationFinished(
                    new Result(sourceExpression, "Invalid address", null));
            return;
        }

        TypeInfo typeInfo;
        try {
            typeInfo = parseType(parts.length >= 2 ? parts[1].trim() : "");
        } catch (NumberFormatException e) {
            listener.watchEvaluationFinished(
                    new Result(sourceExpression, "Invalid array size", null));
            return;
        } catch (IllegalArgumentException e) {
            listener.watchEvaluationFinished(
                    new Result(sourceExpression, e.getMessage(), null));
            return;
        }
        Type type = typeInfo.type;
        int size = typeInfo.size;

        var baseExpr = expression;
        if (context.getDebugTarget() instanceof ViceDebugTarget target) {
            int endAddress = address + type.getSize() * size - 1;
            target.getClient().getMemory(address, endAddress)
                    .whenComplete((data, ex) -> {
                        Result result;
                        if (ex != null) {
                            result = new Result(sourceExpression,
                                    ex.getMessage(), errorValue(target));
                        } else if (data.length != type.getSize() * size) {
                            result = new Result(sourceExpression,
                                    "Out of range", errorValue(target));
                        } else {
                            var value = ValueFactory.createValue(target,
                                    baseExpr, type, data, size);
                            result = new Result(sourceExpression, null, value);
                        }
                        listener.watchEvaluationFinished(result);
                    });
        } else {
            listener.watchEvaluationFinished(
                    new Result(sourceExpression, "Wrong debug target!", null));
        }
    }
    
    static Value errorValue(ViceDebugTarget target) {
        return new Value(target, "", "");
    }

    static int parseNumber(String expression) {
        boolean hex = false;
        if (expression.toLowerCase().startsWith("0x")) {
            expression = expression.substring(2);
            hex = true;
        } else if (expression.toLowerCase().startsWith("$")) {
            expression = expression.substring(1);
            hex = true;
        }

        if (hex) {
            return Integer.valueOf(expression, 16);
        }
        return Integer.valueOf(expression);
    }

    static TypeInfo parseType(String text) {
        if (text == null || text.isBlank()) {
            return new TypeInfo(Type.UINT8, 1);
        }
        var matcher = TYPE_AND_SIZE_PATTERN.matcher(text.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "Invalid type specification: " + text);
        }
        var typeName = matcher.group(1);
        Type type = Type.find(typeName);
        if (type == null) {
            throw new IllegalArgumentException("Invalid type: " + typeName);
        }
        String sizeStr = matcher.group(2);
        int size = (sizeStr != null) ? parseNumber(sizeStr) : 1;
        if (size <= 0) {
            throw new IllegalArgumentException(
                    "Array size must be > 0: " + size);
        }
        return new TypeInfo(type, size);
    }

    static record TypeInfo(Type type, int size) {
    }

    static enum Type {
        CHAR("c", "petscii", 1), 
        SCREEN_CODE("s", "sc", 1), 
        INT8("i1", "int8", 1), 
        UINT8("u1", "uint8", 1), 
        INT16("i2", "int16", 2), 
        UINT16("u2","uint16", 2),
        INT32("i4", "int32", 4), 
        UINT32("u4","uint32", 4);

        private final String shortName;
        private final String displayName; 
        private final int size;

        Type(String shortName, String displayName, int size) {
            this.shortName = shortName;
            this.displayName = displayName;
            this.size = size;
        }

        public String getShortName() {
            return shortName;
        }
        
        public String getDisplayName() {
            return displayName;
        }

        public int getSize() {
            return size;
        }

        public static Type find(String typeName) {
            for (var type : values()) {
                if (type.getShortName().equals(typeName) || type.getDisplayName().equals(typeName)) {
                    return type;
                }
            }
            return null;
        }

        public String decode(ByteBuffer buffer, StringBuilder line) {
            return switch (this) {
            case CHAR -> {
                byte v = buffer.get();
                int ch = Byte.toUnsignedInt(v);
                int p = TextMode.ASCII.decode(ch);
                if (line != null) {
                    line.append((char)p);
                }
                yield String.format("'%c' ($%02X)", p, ch);
            }
            case SCREEN_CODE -> {
                byte v = buffer.get();
                int ch = Byte.toUnsignedInt(v);
                int p = TextMode.SCREEN_CODE.decode(ch);
                if (line != null) {
                    line.append((char)p);
                }
                yield String.format("'%c' ($%02X)", p, ch);
            }
            case INT8 -> {
                byte v = buffer.get();
                yield String.format("%d ($%02X)", v, Byte.toUnsignedInt(v));
            }
            case UINT8 -> {
                int v = Byte.toUnsignedInt(buffer.get());
                yield String.format("%1$d ($%1$02X)", v);
            }
            case INT16 -> {
                short v = buffer.getShort();
                yield String.format("%d ($%04X)", v, Short.toUnsignedInt(v));
            }
            case UINT16 -> {
                int v = Short.toUnsignedInt(buffer.getShort());
                yield String.format("%1$d ($%1$04X)", v);
            }
            case INT32 -> {
                int v = buffer.getInt();
                yield String.format("%d ($%08X)", v, Integer.toUnsignedLong(v));
            }
            case UINT32 -> {
                long v = Integer.toUnsignedLong(buffer.getInt());
                yield String.format("%1$d ($%1$08X)", v);
            }
            default -> "?";
            };
        }

    }

    static class ValueFactory {

        static IValue createValue(ViceDebugTarget target, String baseExpr,
                Type type, byte[] data, int size) {
            if (size * type.getSize() != size) {

            }
            ByteBuffer r = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);

            if (size == 1) {
                var displayValue = type.decode(r, null);
                return new Value(target, displayValue, type.getDisplayName());
            }
            
            StringBuilder line = null;
            if (type == Type.CHAR || type == Type.SCREEN_CODE) {
                line = new StringBuilder();
                line.append("\"");
            }
            var value = new Value(target, "...", "%s[%d]".formatted(type.getDisplayName(), size));
            for (int i = 0; i < size; i ++) {
                var name = "%s[%d]".formatted(baseExpr, i);
                var displayValue = type.decode(r, line);
                var elementType = new Value(target, displayValue, type.getDisplayName());
                var variable = new Variable(target, name, elementType);
                value.addVariable(variable);
            }
            if (type == Type.CHAR || type == Type.SCREEN_CODE) {
                line.append("\"");
                value.setValue(line.toString());
            }
            return value;
        }
    }

    static class Result implements IWatchExpressionResult {

        private String expression;
        private String errorMessage;
        private IValue value;

        public Result(String expression, String errorMessage, IValue value) {
            this.expression = expression;
            this.errorMessage = errorMessage;
            this.value = value;
        }
        
        @Override
        public IValue getValue() {
            return value;
        }

        @Override
        public boolean hasErrors() {
            return errorMessage != null;
        }

        @Override
        public String[] getErrorMessages() {
            return errorMessage != null ? new String[] { errorMessage }
                    : new String[0];
        }

        @Override
        public String getExpressionText() {
            return expression;
        }

        @Override
        public DebugException getException() {
            return null;
        }

    }

    static class Value implements IValue {

        private final ViceDebugTarget target;
        
        private String value;
        private String type;
        
        private List<IVariable> variables;

        public Value(ViceDebugTarget target, String value, String type) {
            this.target = target;
            this.value = value;
            this.type = type;
        }
        
        public void setValue(String value) {
            this.value = value;
        }

        public void addVariable(IVariable variable) {
            if (variables == null) {
                variables = new ArrayList<IVariable>();
            }
            variables.add(variable);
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

        @Override
        public String getReferenceTypeName() throws DebugException {
            return type;
        }

        @Override
        public String getValueString() throws DebugException {
            return value;
        }

        @Override
        public boolean isAllocated() throws DebugException {
            return false;
        }

        @Override
        public IVariable[] getVariables() throws DebugException {
            return variables != null && !variables.isEmpty() ? variables.toArray(new IVariable[0]) : new IVariable[0];
        }

        @Override
        public boolean hasVariables() throws DebugException {
            return variables != null && !variables.isEmpty();
        }

    }
    
    static class Variable extends ViceDebugElement implements IVariable {
        
        private final String name;
        private final IValue value;

        public Variable(ViceDebugTarget target, String name, IValue value) {
            super(target);
            this.name = name;
            this.value = value;
        }
        
        @Override
        public void setValue(String expression) throws DebugException {
        }

        @Override
        public void setValue(IValue value) throws DebugException {
        }

        @Override
        public boolean supportsValueModification() {
            return false;
        }

        @Override
        public boolean verifyValue(String expression) throws DebugException {
            return false;
        }

        @Override
        public boolean verifyValue(IValue value) throws DebugException {
            return false;
        }

        @Override
        public IValue getValue() throws DebugException {
            return value;
        }

        @Override
        public String getName() throws DebugException {
            return name;
        }

        @Override
        public String getReferenceTypeName() throws DebugException {
            return null;
        }

        @Override
        public boolean hasValueChanged() throws DebugException {
            return false;
        }
        
    }

}
