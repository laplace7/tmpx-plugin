package at.laplace.tmpxplugin.ui.editor;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.hyperlink.AbstractHyperlinkDetector;
import org.eclipse.jface.text.hyperlink.IHyperlink;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;

import at.laplace.tmpxplugin.ASMUtils;
import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.Messages;
import at.laplace.tmpxplugin.ui.editor.PrefixExtractor.Prefix;
import at.laplace.tmpxplugin.ui.editor.PrefixExtractor.PrefixType;

public class IncludeHyperlinkDetector extends AbstractHyperlinkDetector {

    private final PrefixExtractor extractor;

    public IncludeHyperlinkDetector() {
        extractor = new PrefixExtractor();
    }

    @Override
    public IHyperlink[] detectHyperlinks(ITextViewer viewer, IRegion region,
            boolean canShowMultipleHyperlinks) {

        var document = viewer.getDocument();
        int offset = region.getOffset();
        IRegion lineInfo = null;
        try {
            lineInfo = document.getLineInformationOfOffset(offset);
        } catch (BadLocationException e) {
        }
        if (lineInfo == null) {
            return null;
        }
        Prefix prefix = extractor.getPrefix(viewer, offset);
        if (!prefix.hasType(PrefixType.INCLUDE)) {
            return null;
        }

        var source = ASMUtils.getSourceFolder(document);
        if (source == null) {
            return null;
        }

        var word = prefix.word();
        var includeFile = IPath.fromPortableString(word);
        var file = source.getFile(includeFile);
        if (file.exists()) {
            var sourceRegion = new Region(prefix.offset(), word.length());
            return new IHyperlink[] { new FileLink(sourceRegion, file) };
        }
        return null;
    }

    private record FileLink(IRegion region, IFile target)
            implements IHyperlink {

        @Override
        public IRegion getHyperlinkRegion() {
            return region;
        }

        @Override
        public String getTypeLabel() {
            return Messages.GO_TO_DECLARATION_LABEL;
        }

        @Override
        public String getHyperlinkText() {
            return Messages.GO_TO_DECLARATION_TEXT.formatted(target.toString());
        }

        @Override
        public void open() {
            try {
                IWorkbenchPage page = PlatformUI.getWorkbench()
                        .getActiveWorkbenchWindow().getActivePage();
                IDE.openEditor(page, target, true);
            } catch (Exception e) {
                Activator.getDefault().getLog().log(new Status(Status.ERROR,
                        Constants.PLUGIN_ID, Status.OK, "Open link error", e));
            }
        }
    }
}
