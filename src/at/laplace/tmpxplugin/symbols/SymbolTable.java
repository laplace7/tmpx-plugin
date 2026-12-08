package at.laplace.tmpxplugin.symbols;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceVisitor;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Status;

import at.laplace.tmpxplugin.Activator;
import at.laplace.tmpxplugin.Constants;

public class SymbolTable {

    private final static SymbolTable INSTANCE = new SymbolTable();

    private final Map<String, Map<IPath, FileSymbolTable>> byProject = new ConcurrentHashMap<>();

    private final SymbolParser parser = new SymbolParser();

    public static SymbolTable getInstance() {
        return INSTANCE;
    }

    public List<SymbolLocation> getProjectSymbols(IProject project) {
        if (!isProjectValid(project)) {
            return List.of();
        }
        ensureProjectIndexed(project);

        Map<IPath, FileSymbolTable> files = byProject.get(project.getName());
        if (files == null || files.isEmpty()) {
            return List.of();
        }

        List<SymbolLocation> result = new ArrayList<>();
        for (FileSymbolTable table : files.values()) {
            result.addAll(table.symbols());
        }
        return result;
    }

    private static boolean isProjectValid(IProject project) {
        return project != null && project.isAccessible();
    }

    public void removeFile(IFile file) {
        if (file == null) {
            return;
        }
        Map<IPath, FileSymbolTable> files = byProject
                .get(file.getProject().getName());
        if (files != null) {
            files.remove(file.getProjectRelativePath());
        }
    }

    public void removeProject(IProject project) {
        byProject.remove(project.getName());
    }

    private Map<IPath, FileSymbolTable> getProjectMap(IProject project) {
        var byFile = byProject.get(project.getName());
        if (byFile == null) {
            byFile = new ConcurrentHashMap<IPath, FileSymbolTable>();
            byProject.put(project.getName(), byFile);
        }
        return byFile;
    }

    private void ensureProjectIndexed(IProject project) {
        try {
            var byFile = getProjectMap(project);

            project.accept((IResourceVisitor) resource -> {
                if (resource.getType() == IResource.FILE
                        && isAsmFile((IFile) resource)) {

                    IFile file = (IFile) resource;
                    FileSymbolTable existing = byFile
                            .get(file.getProjectRelativePath());
                    if (existing == null || existing.modificationStamp() != file
                            .getModificationStamp()) {
                        List<SymbolLocation> symbols = parseFile(file);
                        var filePath = file.getProjectRelativePath();
                        byFile.put(filePath, new FileSymbolTable(filePath,
                                file.getModificationStamp(), symbols));
                    }
                }
                return true;
            });
        } catch (CoreException e) {
            Activator.getDefault().getLog()
                    .log(new Status(Status.ERROR, Constants.PLUGIN_ID,
                            Status.OK, "Error while building project index",
                            e));
        }
    }

    private synchronized List<SymbolLocation> parseFile(IFile file) {
        return parser.parse(file);
    }

    private boolean isAsmFile(IFile file) {
        String ext = file.getFileExtension();
        if (ext == null) {
            return false;
        }
        return switch (ext.toLowerCase()) {
        case null -> false;
        case "asm", "inc", "sym", "s" -> true;
        default -> false;
        };
    }

    public SymbolLocation find(IProject project, SymbolKind[] kinds,
            String name) {
        var symbols = getProjectSymbols(project);
        for (var symbol : symbols) {
            if (name.equals(symbol.name())
                    && containsKind(kinds, symbol.kind())) {
                return symbol;
            }
        }
        return null;
    }

    private static boolean containsKind(SymbolKind[] kinds, SymbolKind kind) {
        for (var k : kinds) {
            if (k == kind) {
                return true;
            }
        }
        return false;
    }

    public void lookup(IProject project, SymbolKind[] kinds,
            SymbolTableListener listener) {
        if (!isProjectValid(project)) {
            return;
        }

        ensureProjectIndexed(project);

        var byFile = byProject.get(project.getName());
        if (byFile == null) {
            return;
        }

        for (var kind : kinds) {
            for (var entry : byFile.entrySet()) {
                IPath file = entry.getKey();
                var fileSymbols = entry.getValue();
                var symbols = new ArrayList<SymbolLocation>();
                for (var symbol : fileSymbols.symbols()) {
                    if (symbol.kind() == kind) {
                        symbols.add(symbol);
                    }
                }
                if (!symbols.isEmpty()) {
                    listener.entry(file, kind, symbols);
                }
            }
        }
    }
}
