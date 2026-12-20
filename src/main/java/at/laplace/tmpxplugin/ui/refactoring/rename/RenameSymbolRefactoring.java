package at.laplace.tmpxplugin.ui.refactoring.rename;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.filebuffers.FileBuffers;
import org.eclipse.core.filebuffers.ITextFileBufferManager;
import org.eclipse.core.filebuffers.LocationKind;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentPartitioner;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.rules.FastPartitioner;
import org.eclipse.ltk.core.refactoring.Change;
import org.eclipse.ltk.core.refactoring.CompositeChange;
import org.eclipse.ltk.core.refactoring.Refactoring;
import org.eclipse.ltk.core.refactoring.RefactoringStatus;
import org.eclipse.ltk.core.refactoring.TextFileChange;
import org.eclipse.text.edits.MultiTextEdit;
import org.eclipse.text.edits.ReplaceEdit;

import at.laplace.tmpxplugin.Constants;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.symbols.ProjectSourceFilter;
import at.laplace.tmpxplugin.symbols.SymbolTable;
import at.laplace.tmpxplugin.ui.editor.ASMPartitionScanner;

public class RenameSymbolRefactoring extends Refactoring {

    private final IProject project;
    private final String oldName;
    private final IFile file;
    private final IRegion region;
    private String newName;

    public RenameSymbolRefactoring(IProject project, IFile file, IRegion region,
            String oldName) {
        this.project = project;
        this.file = file;
        this.region = region;
        this.oldName = oldName;
        this.newName = oldName;
    }

    public void setNewName(String newName) {
        this.newName = newName;
    }

    public String getOldName() {
        return oldName;
    }

    @Override
    public String getName() {
        return "Rename Symbol '" + oldName + "'";
    }

    @Override
    public RefactoringStatus checkInitialConditions(IProgressMonitor pm) {
        if (oldName == null || oldName.isBlank()) {
            return RefactoringStatus
                    .createFatalErrorStatus("No valid symbol selected.");
        }
        return new RefactoringStatus();
    }

    @Override
    public RefactoringStatus checkFinalConditions(IProgressMonitor pm) {
        if (newName == null || newName.isBlank()) {
            return RefactoringStatus
                    .createFatalErrorStatus("The new name must not be empty.");
        }
        if (!isValidSymbolName(newName)) {
            return RefactoringStatus.createFatalErrorStatus(
                    "Invalid symbol name. Must start with a letter or '_' and contain only letters, digits, '_', or '@'.");
        }
        if (newName.equals(oldName)) {
            return RefactoringStatus.createWarningStatus(
                    "The new name is identical to the old name.");
        }
        var existingSymbol = SymbolTable.getInstance().find(project,
                ProjectSourceFilter.of(project), newName);
        if (existingSymbol != null) {
            return RefactoringStatus.createWarningStatus("Symbol '" + newName
                    + "' is already defined and will cause a redefinition.");
        }
        return new RefactoringStatus();
    }

    public static boolean isValidSymbolName(String name) {
        if (name == null || name.isEmpty()
                || !TmpScanner.isWordStart(name.charAt(0))) {
            return false;
        }
        for (int i = 1; i < name.length(); i++) {
            if (!TmpScanner.isWordPart(name.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Change createChange(IProgressMonitor pm) throws CoreException {
        CompositeChange rootChange = new CompositeChange(getName());
        Pattern symbolPattern = Pattern.compile("(?<![a-zA-Z0-9_@])"
                + Pattern.quote(oldName) + "(?![a-zA-Z0-9_@])");

        if (file != null && region != null) {
            renameLocalSymbol(rootChange, symbolPattern);
        } else {
            renameGlobalSymbol(rootChange, symbolPattern);
        }

        return rootChange;
    }

    private void renameLocalSymbol(CompositeChange rootChange,
            Pattern symbolPattern) throws CoreException {
        TextFileChange fileChange = createFileChange(file, symbolPattern,
                region);
        if (fileChange != null) {
            rootChange.add(fileChange);
        }
    }

    private void renameGlobalSymbol(CompositeChange rootChange,
            Pattern symbolPattern) throws CoreException {
        var asmContentType = Platform.getContentTypeManager()
                .getContentType(Constants.CONTENT_TYPE_ID);
        var projectFilter = ProjectSourceFilter.of(project);

        project.accept(resource -> {
            if (resource instanceof IFile file && asmContentType != null
                    && asmContentType.isAssociatedWith(file.getName())
                    && projectFilter.test(file.getProjectRelativePath())) {
                TextFileChange fileChange = createFileChange(file,
                        symbolPattern, null);
                if (fileChange != null) {
                    rootChange.add(fileChange);
                }
            }
            return true;
        });

    }

    private TextFileChange createFileChange(IFile file, Pattern pattern,
            IRegion region) throws CoreException {
        ITextFileBufferManager bufferManager = FileBuffers
                .getTextFileBufferManager();
        IPath path = file.getFullPath();
        bufferManager.connect(path, LocationKind.IFILE, null);
        try {
            IDocument doc = bufferManager
                    .getTextFileBuffer(path, LocationKind.IFILE).getDocument();

            boolean attachedOwnPartitioner = false;
            IDocumentPartitioner partitioner = doc.getDocumentPartitioner();
            if (partitioner == null) {
                partitioner = new FastPartitioner(new ASMPartitionScanner(),
                        new String[] { Constants.PARTITION_STRING,
                                Constants.PARTITION_COMMENT_SINGLE });
                partitioner.connect(doc);
                doc.setDocumentPartitioner(partitioner);
                attachedOwnPartitioner = true;
            }

            try {
                Matcher matcher = pattern.matcher(doc.get());
                MultiTextEdit multiEdit = new MultiTextEdit();

                while (matcher.find()) {
                    int start = matcher.start();
                    String contentType = doc.getPartition(start).getType();

                    if (Constants.PARTITION_STRING.equals(contentType)
                            || Constants.PARTITION_COMMENT_SINGLE
                                    .equals(contentType)) {
                        continue;
                    }
                    if (region == null || region.getOffset() <= start && matcher
                            .end() < region.getOffset() + region.getLength()) {
                        multiEdit.addChild(new ReplaceEdit(start,
                                matcher.end() - start, newName));
                    }
                }

                if (multiEdit.hasChildren()) {
                    TextFileChange change = new TextFileChange(file.getName(),
                            file);
                    change.setEdit(multiEdit);
                    String ext = file.getFileExtension();
                    change.setTextType(ext != null ? ext : "asm");
                    return change;
                }
                return null;
            } catch (BadLocationException e) {
                return null;
            } finally {
                if (attachedOwnPartitioner) {
                    partitioner.disconnect();
                    doc.setDocumentPartitioner(null);
                }
            }
        } finally {
            bufferManager.disconnect(path, LocationKind.IFILE, null);
        }
    }
}
