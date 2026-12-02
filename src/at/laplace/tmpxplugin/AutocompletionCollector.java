package at.laplace.tmpxplugin;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.IResourceDeltaVisitor;
import org.eclipse.core.resources.IResourceVisitor;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.resources.WorkspaceJob;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;

import at.laplace.tmpxplugin.scanner.ITokenFactory;
import at.laplace.tmpxplugin.scanner.ReuseTokenFactory;
import at.laplace.tmpxplugin.scanner.StringScanner;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.scanner.Token;
import at.laplace.tmpxplugin.scanner.TokenType;
import at.laplace.tmpxplugin.symbols.SymbolLocation;

public class AutocompletionCollector implements IResourceChangeListener, IResourceDeltaVisitor, IResourceVisitor{

    public void resourceChanged(IResourceChangeEvent event) {

        switch (event.getType()){
        case IResourceChangeEvent.PRE_DELETE:
            break;
        case IResourceChangeEvent.POST_CHANGE:
        case IResourceChangeEvent.POST_BUILD:
        case IResourceChangeEvent.PRE_REFRESH:
            try {
                event.getDelta().accept(this);
            } catch (CoreException ex){
                //error
                ex.printStackTrace();
            }
            break;
        }
    }

    public boolean visit(IResourceDelta delta) throws CoreException {

        if (delta.getResource() == null || delta.getResource().getProject() == null){
            return true;
        }

        IResource resource = delta.getResource();

        if (delta.getKind() == IResourceDelta.REMOVED){
            return true;
        }

        return visit(resource);

    }


    private void scanFile(final IFile file, final String project) throws CoreException {

        var scanFileJob = new ScanJob("Auto Completion collector job: " + file.getName(), file);
        scanFileJob.setPriority(Job.SHORT);
        scanFileJob.schedule();
    }

    public void init() {

        IWorkspace workspace = ResourcesPlugin.getWorkspace();
        try {
            workspace.getRoot().accept(this);
        } catch (CoreException e) {
            e.printStackTrace();
        }

    }

    public boolean visit(IResource resource) throws CoreException {

        if (resource.getType() == IResource.ROOT){
            return true;
        }

        if (resource.getProject() == null
                || resource.isVirtual()
                || !resource.getProject().isAccessible()
                || !resource.getProject().hasNature(Constants.NATURE_ID)){

            return false;
        }

        if (resource.getType() == IResource.PROJECT){
            IProject project = (IProject) resource;
            return project.isOpen();
        }

        if (resource.getType() == IResource.FOLDER){

            IFolder folder = (IFolder) resource;
            return folder.findMember(Constants.NO_FOLDER_SCAN) == null;
        }

        if (resource.getType() == IResource.FILE){
            IFile file = (IFile) resource;
            boolean scan = true;
            IResource res = file.getParent();
            while (scan && res != null && res.getType() == IResource.FOLDER){
                scan &= ((IFolder) res).findMember(Constants.NO_FOLDER_SCAN) == null;
                res = res.getParent();
            }

            String ext = file.getFileExtension();
            if (scan && ext != null && Patterns.EXTENSION_PATTERN_ALL.matcher(ext).matches()){
                String project = resource.getProject().getName();
                scanFile(file, project);
            }
        }

        return resource.getType() == IResource.ROOT;
    }
    
    private final class ScanJob extends WorkspaceJob {
        
        private final IFile file;

        List<SymbolLocation> labels;
        List<SymbolLocation> constig;
        List<SymbolLocation> macros;
        List<SymbolLocation> blocks;

        private int lineNumber;
        private int labelColumn;
        private StringScanner scanner; 
        private TmpScanner<Token> tokenizer;
        private Token token;
        private boolean globalScope;

        private ScanJob(String name, IFile file) {
            super(name);
            this.file = file;
        }

        @Override
        public IStatus runInWorkspace(IProgressMonitor monitor) throws CoreException {


            if (monitor == null){
                monitor = new NullProgressMonitor();
            }

            labels = new ArrayList<SymbolLocation>();
            constig = new ArrayList<SymbolLocation>();
            macros = new ArrayList<SymbolLocation>();
            blocks = new ArrayList<SymbolLocation>();
            
            scanner = new StringScanner();
            ITokenFactory<Token> tokenFactory = new ReuseTokenFactory();
            tokenizer = new TmpScanner<Token>(tokenFactory);
            // local scopes are between: .block ... .bend and .macro .endm
            globalScope = true;
         
            try (var inputStreamReader = new InputStreamReader(file.getContents(true));
                    var reader = new BufferedReader(inputStreamReader ,8192)) {
                String line = null;
                monitor.beginTask("Scanning file: " + file.getName(), 1);
                lineNumber = 0;
                for (lineNumber = 0; (line = reader.readLine()) != null; lineNumber ++){

                    if(monitor.isCanceled())
                        throw new OperationCanceledException();
                    
                    if (line.isEmpty()) {
                        continue;
                    }
                    
                    scanner.setLine(line);
                    nextToken();
                    
                    scanLine();
                }
                
                Collections.sort(labels, (a, b) -> byName(a, b));
                Collections.sort(macros, (a, b) -> byName(a, b));
                Collections.sort(constig, (a, b) -> byName(a, b));
                Collections.sort(blocks, (a, b) -> byName(a, b));

                synchronized (file) {
                    file.setSessionProperty(Constants.LABELS_SESSION_KEY, labels);
                    file.setSessionProperty(Constants.MACROS_SESSION_KEY, macros);
                    file.setSessionProperty(Constants.CONST_SESSION_KEY, constig);
                    file.setSessionProperty(Constants.BLOCKS_SESSION_KEY, blocks);
                }

                monitor.worked(1);

            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                monitor.done();
            }

            return Status.OK_STATUS;
        }
        
        private static int byName(SymbolLocation a, SymbolLocation b) {
            return a.name().compareTo(b.name());
        }

        private void nextToken() {
            token = tokenizer.evaluate(scanner);
        }
        
        private void skipWhiteToken() {
            if (token.type == TokenType.WHITESPACE) {
                nextToken();
            }
        }
        
        private void scanLine() {
            String label = null;
            labelColumn = tokenizer.getTokenColumn();
            if (token.type == TokenType.OTHER) {
                label = token.text;
                // consume the "label" token
                nextToken();
            }
            
            // Two cases:
            // 1) skip the white spaces after the label
            // 2) the line starts with white spaces, skip them
            skipWhiteToken();
            
            String directive = token.type == TokenType.DIRECTIVE ? token.text : null;

            if (globalScope && label != null) {
                addLabel(label);
            }
            
            if (beginLocalScope(directive)) {
                globalScope = false;
            } else if (endLocalScope(directive)) {
                globalScope = true;
            }
        }
        
        private SymbolLocation location(String name, String data) {
            return new SymbolLocation(name, file, lineNumber, labelColumn, data);
        }

        private SymbolLocation location(String name) {
            return location(name, null);
        }
        
        private void addAssignment(String label) {
            nextToken();
            skipWhiteToken();
            var builder = new StringBuilder();
            while (isPartOfValue(token)) {
                builder.append(token.text);
                nextToken();
            }
            var value = builder.toString().trim();
            constig.add(location(label, value.isEmpty() ? null : value));
        }
        
        private static boolean isPartOfValue(Token token) {
            return switch(token.type) {
            case COMMENT, EOL -> false;
            default -> true;
            };
        }
        
        private void addLabel(String label) {
            // label
            // label = value
            // label .macro or .segment
            if (token.type == TokenType.DIRECTIVE) {
                switch (token.text) {
                case ".macro":
                case ".segment":
                    // the label of a macro/segment must be on the same line
                    macros.add(location("#" + label));
                    break;
                case ".var":
                    addAssignment(label);
                    break;
                case ".include":
                    labels.add(location(label));
                    break;
                default:
                    labels.add(location(label));
                }
            } else if (token.type == TokenType.OPERATOR && token.text.equals("=")) {
                addAssignment(label);
            } else {
                // TODO implement detection of blocks!
                // this is either a regular label,
                // or the label of a block, we do not
                // distinguish between those here
                labels.add(location(label));
            }
        }
        
        private static boolean beginLocalScope(String directive) {
            return ".block".equals(directive) || ".macro".equals(directive);
        }
        
        private static boolean endLocalScope(String directive) {
            return ".bend".equals(directive) || ".endm".equals(directive);
        }
        
    }


}