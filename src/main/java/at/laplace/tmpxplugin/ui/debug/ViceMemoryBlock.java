package at.laplace.tmpxplugin.ui.debug;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.PlatformObject;
import org.eclipse.debug.core.DebugEvent;
import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.model.IDebugTarget;
import org.eclipse.debug.core.model.IMemoryBlock;
import org.eclipse.debug.core.model.IMemoryBlockExtension;
import org.eclipse.debug.core.model.IMemoryBlockRetrieval;
import org.eclipse.debug.core.model.MemoryByte;

import at.laplace.tmpxplugin.Constants;

public class ViceMemoryBlock extends PlatformObject
        implements IMemoryBlock, IMemoryBlockExtension {

    private final ViceDebugTarget target;
    private final String expression;
    private final BigInteger baseAddress;
    private final long byteLength;
    private byte[] cachedBytes;
    private MemoryByte[] memoryBytes;
    private final List<Object> connections;

    public ViceMemoryBlock(ViceDebugTarget target, String expression,
            long startAddress, long length) {
        this.target = target;
        this.expression = expression;
        this.baseAddress = BigInteger.valueOf(startAddress & 0xFFFFL);
        this.byteLength = Math.max(1L, length);
        this.cachedBytes = new byte[(int) Math.min(this.byteLength, 0x10000L)];
        this.memoryBytes = new MemoryByte[cachedBytes.length];

        for (int i = 0; i < cachedBytes.length; i++) {
            var byteValue = cachedBytes[i];
            memoryBytes[i] = new MemoryByte(byteValue);
        }
        
        this.connections = new ArrayList<Object>();
    }

    public void refresh() {
        int start = baseAddress.intValue() & 0xFFFF;
        int end = (int) Math.min(0xFFFFL, start + byteLength - 1L);
        target.getClient().getMemory(start, end).thenAccept(data -> {
            if (data == null || data.length == 0) {
                return;
            }
            synchronized (this) {
                int len = Math.min(data.length, memoryBytes.length);
                this.cachedBytes = new byte[len];
                System.arraycopy(data, 0, this.cachedBytes, 0, len);
                for (int i = 0; i < len; i++) {
                    this.memoryBytes[i] = new MemoryByte(this.cachedBytes[i]);
                }
            }
            DebugPlugin manager = DebugPlugin.getDefault();
            if (manager != null) {
                manager.fireDebugEventSet(
                        new DebugEvent[] { new DebugEvent(this,
                                DebugEvent.CHANGE, DebugEvent.CONTENT) });
            }
        });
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
    public long getStartAddress() {
        return baseAddress.longValue();
    }

    @Override
    public long getLength() {
        return byteLength;
    }

    @Override
    public byte[] getBytes() throws DebugException {
        synchronized (this) {
            return cachedBytes;
        }
    }

    @Override
    public boolean supportsValueModification() {
        return false;
    }

    @Override
    public void setValue(long offset, byte[] bytes) throws DebugException {
        throw new DebugException(null);
    }

    @Override
    public String getExpression() {
        return expression;
    }

    @Override
    public BigInteger getBigBaseAddress() throws DebugException {
        return baseAddress;
    }

    @Override
    public BigInteger getMemoryBlockStartAddress() throws DebugException {
        return baseAddress;
    }

    @Override
    public BigInteger getMemoryBlockEndAddress() throws DebugException {
        return baseAddress.add(BigInteger.valueOf(byteLength - 1));
    }

    @Override
    public BigInteger getBigLength() throws DebugException {
        return BigInteger.valueOf(byteLength);
    }

    @Override
    public int getAddressSize() throws DebugException {
        return 2;
    }

    @Override
    public boolean supportBaseAddressModification() throws DebugException {
        return false;
    }

    @Override
    public boolean supportsChangeManagement() {
        return false;
    }

    @Override
    public void setBaseAddress(BigInteger address) throws DebugException {
    }

    @Override
    public MemoryByte[] getBytesFromOffset(BigInteger unitOffset,
            long addressableUnits) throws DebugException {
        if (unitOffset == null || addressableUnits <= 0) {
            return new MemoryByte[0];
        }

        int start;
        try {
            start = unitOffset.intValueExact();
        } catch (ArithmeticException ex) {
            return new MemoryByte[0];
        }

        synchronized (this) {
            if (start < 0 || start >= memoryBytes.length) {
                return new MemoryByte[0];
            }
            int len = (int) Math.min(addressableUnits,
                    memoryBytes.length - start);
            MemoryByte[] result = new MemoryByte[len];
            System.arraycopy(memoryBytes, start, result, 0, len);
            return result;
        }
    }

    @Override
    public MemoryByte[] getBytesFromAddress(BigInteger address, long units)
            throws DebugException {
        if (address == null || units <= 0) {
            return new MemoryByte[0];
        }
        BigInteger offset = address.subtract(this.baseAddress);
        return getBytesFromOffset(offset, units);
    }

    @Override
    public void setValue(BigInteger offset, byte[] bytes)
            throws DebugException {
    }

    @Override
    public void connect(Object client) {
        connections.add(client);
    }

    @Override
    public void disconnect(Object client) {
        connections.remove(client);
    }

    @Override
    public Object[] getConnections() {
        return connections.toArray();
    }

    @Override
    public void dispose() throws DebugException {
        target.removeMemoryBlock(this);
    }

    @Override
    public IMemoryBlockRetrieval getMemoryBlockRetrieval() {
        return target;
    }

    @Override
    public int getAddressableSize() throws DebugException {
        return 1;
    }

}