package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.ui.memory.IMemoryRendering;
import org.eclipse.debug.ui.memory.IMemoryRenderingTypeDelegate;

public class ViceHexRenderingFactory implements IMemoryRenderingTypeDelegate {

    @Override
    public IMemoryRendering createRendering(String id) throws CoreException {
        return new ViceHexRendering(id);
    }
}