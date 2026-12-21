package at.laplace.tmpxplugin.ui.debug;

import java.math.BigInteger;

import org.eclipse.core.runtime.PlatformObject;
import org.eclipse.debug.core.DebugEvent;
import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.model.IDebugTarget;
import org.eclipse.debug.core.model.IMemoryBlock;

import at.laplace.tmpxplugin.Constants;

public class ViceMemoryBlock extends PlatformObject implements IMemoryBlock {

    private final ViceDebugTarget target;
    private final BigInteger baseAddress;
    private final long byteLength;
    private byte[] cachedBytes;

    public ViceMemoryBlock(ViceDebugTarget target, long startAddress,
            long length) {
        this.target = target;
        this.baseAddress = BigInteger.valueOf(startAddress & 0xFFFFL);
        this.byteLength = Math.max(1L, length);
        this.cachedBytes = new byte[(int) Math.min(this.byteLength, 0x10000L)];
    }

    public void refresh() {
        int start = baseAddress.intValue() & 0xFFFF;
        int end = (int) Math.min(0xFFFFL, start + byteLength - 1L);
        target.getClient().getMemory(start, end).thenAccept(data -> {
            if (data != null && data.length > 0) {
                synchronized (this) {
                    this.cachedBytes = data;
                }
                DebugPlugin manager = DebugPlugin.getDefault();
                if (manager != null) {
                    manager.fireDebugEventSet(new DebugEvent[] {
                            new DebugEvent(this, DebugEvent.CHANGE,
                                    DebugEvent.CONTENT) });
                }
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

}