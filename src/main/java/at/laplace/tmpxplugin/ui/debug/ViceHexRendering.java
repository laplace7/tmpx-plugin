package at.laplace.tmpxplugin.ui.debug;

import org.eclipse.debug.core.DebugEvent;
import org.eclipse.debug.core.DebugException;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.IDebugEventSetListener;
import org.eclipse.debug.core.model.IMemoryBlock;
import org.eclipse.debug.ui.memory.AbstractMemoryRendering;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.FontData;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;

public class ViceHexRendering extends AbstractMemoryRendering
        implements IDebugEventSetListener {

    private TextMode textMode = TextMode.SCREEN_CODE;
    private Combo modeCombo;
    
    private Control control;
    private Text text;
    private Font monoFont;

    public ViceHexRendering(String renderingId) {
        super(renderingId);
    }

    @Override
    public Control createControl(Composite parent) {
        textMode = readTextMode(textMode);
        
        Composite container = new Composite(parent, SWT.NONE);
        GridLayout layout = new GridLayout(1, false);
        layout.marginWidth = 0;
        layout.marginHeight = 0;
        layout.verticalSpacing = 2;
        container.setLayout(layout);

        createHeaderComposite(container);
        
        text = new Text(container,
                SWT.MULTI | SWT.READ_ONLY | SWT.V_SCROLL | SWT.H_SCROLL);
        text.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        FontData fd = Display.getDefault().getSystemFont().getFontData()[0];
        monoFont = new Font(Display.getDefault(), "Monospace", fd.getHeight(),
                SWT.NONE);
        text.setFont(monoFont);

        DebugPlugin.getDefault().addDebugEventListener(this);
        refreshView();
        return container;
    }
    
    private static TextMode readTextMode(TextMode defaultValue) {
        IPreferenceStore store = Activator.getDefault().getPreferenceStore();
        var mode = store.getString(Constants.PREFERENCES_MEMORY_TEXT_MODE);
        try {
            return TextMode.valueOf(mode);
        } catch (IllegalArgumentException e) {
            return defaultValue;
        }
    }
    
    private void writeTextMode(TextMode value) {
        IPreferenceStore store = Activator.getDefault().getPreferenceStore();
        store.setValue(Constants.PREFERENCES_MEMORY_TEXT_MODE, value.name());
    }
    
    private void createHeaderComposite(Composite parent) {
        Composite header = new Composite(parent, SWT.NONE);
        header.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        GridLayout layout = new GridLayout(2, false);
        layout.marginWidth = 6;
        layout.marginHeight = 3;
        header.setLayout(layout);

        Label label = new Label(header, SWT.NONE);
        label.setText("Charset:");

        modeCombo = new Combo(header, SWT.DROP_DOWN | SWT.READ_ONLY);
        modeCombo.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        for (TextMode mode : TextMode.values()) {
            modeCombo.add(mode.toString());
        }
        modeCombo.select(textMode.ordinal());

        modeCombo.addListener(SWT.Selection, e -> {
            int idx = modeCombo.getSelectionIndex();
            if (idx >= 0 && idx < TextMode.values().length) {
                textMode = TextMode.values()[idx];
                writeTextMode(textMode);
                refreshView();
            }
        });
    }
    
    @Override
    public Control getControl() {
        return control;
    }

    @Override
    public void handleDebugEvents(DebugEvent[] events) {
        for (DebugEvent event : events) {
            if (event.getSource() == getMemoryBlock()
                    && (event.getKind() == DebugEvent.CHANGE
                            || event.getKind() == DebugEvent.CONTENT)) {
                asyncRefresh();
            }
        }
    }

    private void asyncRefresh() {
        if (text == null || text.isDisposed()) {
            return;
        }
        text.getDisplay().asyncExec(this::refreshView);
    }

    private void refreshView() {
        if (text == null || text.isDisposed()) {
            return;
        }
        IMemoryBlock block = getMemoryBlock();
        if (block == null) {
            text.setText("");
            return;
        }

        byte[] bytes;
        try {
            bytes = block.getBytes();
        } catch (DebugException e) {
            text.setText(e.getMessage());
            return;
        }

        long baseAddr = block.getStartAddress();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes.length; i += 16) {
            sb.append(String.format("%04X: ", (baseAddr + i) & 0xFFFFL));
            StringBuilder ascii = new StringBuilder(16);
            for (int j = 0; j < 16 && i + j < bytes.length; j++) {
                int v = bytes[i + j] & 0xFF;
                sb.append(String.format("%02X ", v));
                ascii.append(textMode.decode(v));
            }
            sb.append(" | ").append(ascii).append('\n');
        }
        text.setText(sb.toString());
    }

    @Override
    public void dispose() {
        DebugPlugin.getDefault().removeDebugEventListener(this);
        if (monoFont != null && !monoFont.isDisposed()) {
            monoFont.dispose();
        }
        super.dispose();
    }
}