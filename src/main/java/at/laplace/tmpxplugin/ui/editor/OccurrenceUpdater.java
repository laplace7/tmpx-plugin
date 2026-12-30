package at.laplace.tmpxplugin.ui.editor;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModelExtension;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.viewers.SelectionChangedEvent;

import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.scanner.TmpScanner;

public class OccurrenceUpdater {
    
    private Annotation[] currentOccurrences;
    
    OccurrenceUpdater() {
        currentOccurrences = new Annotation[0];
    }
    
    public void update(ISourceViewer viewer, SelectionChangedEvent event) {
        if (!(event.getSelection() instanceof ITextSelection selection)) {
            return;
        }
        if (viewer == null || viewer.getDocument() == null) {
            return;
        }

        IAnnotationModel model = viewer.getAnnotationModel();
        if (!(model instanceof IAnnotationModelExtension annotationModel)) {
            return;
        }

        IDocument doc = viewer.getDocument();
        String searchText = getTargetWordOrSelection(doc, selection.getOffset(), selection.getLength());

        Map<Annotation, Position> newAnnotations = new HashMap<>();

        if (searchText != null && searchText.length() >= 1) {
            String content = doc.get();
            for (int index = 0; (index = content.indexOf(searchText, index)) != -1; index += searchText.length()) {
                if (!isCompleteWord(index, searchText, content)) {
                    continue;
                }
                Annotation annotation = new Annotation(Constants.OCCURENCE_MARKER_ID, false, "Occurrence");
                newAnnotations.put(annotation, new Position(index, searchText.length()));
            }
        }

        annotationModel.replaceAnnotations(
                currentOccurrences,
                newAnnotations
        );

        currentOccurrences = newAnnotations.keySet().toArray(new Annotation[0]);
    }
    
    private static boolean isCompleteWord(int index, String searchText, String content) {
        if (index > 0 && TmpScanner.isWordPart(content.charAt(index - 1))) {
            return false;
        }
        int endIndex = index + searchText.length();
        if (endIndex < content.length() && TmpScanner.isWordPart(content.charAt(endIndex))) {
            return false;
        }
        return true;
    }
    
    private String getTargetWordOrSelection(IDocument doc, int offset, int length) {
        try {
            if (length == 0) {
                return null;
            }
            var selectedText = doc.get(offset, length);
            var selectedWord = extractWordAtOffset(doc, offset);
            // select complete words only!
            return selectedText.equals(selectedWord) ? selectedWord : null;
        } catch (BadLocationException e) {
            return null;
        }
    }

    private String extractWordAtOffset(IDocument doc, int offset) throws BadLocationException {
        int length = doc.getLength();
        if (offset < 0 || offset >= length) return null;

        int start = offset;
        while (start > 0 && TmpScanner.isWordPart(doc.getChar(start - 1))) {
            start--;
        }
        int end = offset;
        while (end < length && TmpScanner.isWordPart(doc.getChar(end))) {
            end++;
        }
        return (end > start) ? doc.get(start, end - start) : null;
    }
}
