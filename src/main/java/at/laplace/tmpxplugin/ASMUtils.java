package at.laplace.tmpxplugin;

import java.io.File;
import java.net.URI;

import org.eclipse.core.filebuffers.FileBuffers;
import org.eclipse.core.filebuffers.ITextFileBuffer;
import org.eclipse.core.filebuffers.ITextFileBufferManager;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.IPath;
import org.eclipse.jface.text.IDocument;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.texteditor.ITextEditor;

import at.laplace.tmpxplugin.ui.properties.ProjectPropertyHelper;

public class ASMUtils {

    public static File toFile(IResource resource) {
        return resource.getLocation().toFile();
    }
    
    public static IFile getFileFromEditor(ITextEditor editor) {
        if (editor == null) {
            return null;
        }
        IEditorInput input = editor.getEditorInput();
        if (input instanceof IFileEditorInput fileInput) {
            return fileInput.getFile();
        }
        if (input != null) {
            IResource resource = input.getAdapter(IResource.class);
            if (resource instanceof IFile file) {
                return file;
            }
        }
        return null;
    }
    
    public static IFile getFileFromDocument(IDocument document) {
        if (document == null) {
            return null;
        }
        ITextFileBufferManager manager = FileBuffers.getTextFileBufferManager();
        ITextFileBuffer buffer = manager.getTextFileBuffer(document);
        if (buffer == null) {
            return null;
        }
        IPath location = buffer.getLocation();
        if (location == null || location.segmentCount() < 2) {
            return null;
        }
        return ResourcesPlugin.getWorkspace().getRoot().getFile(location);
    }
    
    public static IProject getProjectFromDocument(IDocument document) {
        IFile file = ASMUtils.getFileFromDocument(document);
        if (file == null) {
            return null;
        }

        return file.getProject();
    }
    
    public static IFolder getSourceFolder(IDocument document) {
        if (document == null) {
            return null;
        }
        
        var project = ASMUtils.getProjectFromDocument(document);
        if (project == null) {
            return null;
        }

        var store = ProjectPropertyHelper.getStore(project);
        if (store == null) {
            return null;
        }

        var sourceDir = ProjectPropertyHelper.getSourceFolder(project, store);
        return sourceDir;
    }
    
    public static IFile findFile(File file) {
        return findFile(file, true);
    }
    
    public static IFile findFile(File file, boolean exists) {
        URI fileUri = file.toURI();
        for (var resource : ResourcesPlugin.getWorkspace().getRoot()
                .findFilesForLocationURI(fileUri)) {
            if (resource instanceof IFile fileResource && (!exists || resource.exists())) {
                return fileResource;
            }
        }
        return null;
    }
    
    public static IFolder findFolder(File file) {
        return findFolder(file, true);
    }
    
    public static IFolder findFolder(File file, boolean exists) {
        URI fileUri = file.toURI();
        for (var resource : ResourcesPlugin.getWorkspace().getRoot()
                .findContainersForLocationURI(fileUri)) {
            if (resource instanceof IFolder folder && (!exists || resource.exists())) {
                return folder;
            }
        }
        return null;
    }

}
