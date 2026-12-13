package at.laplace.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.BadPositionCategoryException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.IDocumentPartitioner;
import org.eclipse.jface.text.IDocumentPartitioningListener;
import org.eclipse.jface.text.IPositionUpdater;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITypedRegion;
import org.eclipse.jface.text.Position;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import at.laplace.tmpxplugin.symbols.SymbolTree;
import at.laplace.tmpxplugin.symbols.TreeObjectType;

public class SymbolTreeTest {
    
    private static Document document;
    private static SymbolTree tree;
    
    @BeforeAll
    public static void init() {
        document = new Document(
                """
                define = 1
                
                macro1 .macro
                ml1
                    jmp ml1
                    .endm
                
                macro2 .macro
                ml2
                    jmp ml2
                    .endm
                
                block1
                ; comment
                   ; comment
                    .block
                
                innerLoop1
                
                innerScope
                    .block
                innerLoop2
                    jmp innerLoop2
                    .bend
                
                    jmp innerLoop1
                
                    .bend
                
                block2
                    .block
                
                innerLoop3
                    jmp innerLoop3
                
                    .bend
                
                """);
        tree = new SymbolTree();
        tree.parse(document);
    }
    
    @AfterAll
    public static void clean() {
        document = null;
        tree = null;
    }
    
    @SuppressWarnings("unused")
    private List<String> getSymbols(int offset) {
        return tree.getSymbolsInScope(offset, (type) -> true);
    }
    
    @Test
    public void testCommentBetweenLabelAndBlock() {
        var blocks = tree.getGroups(TreeObjectType.BLOCK);
        var block = Arrays.asList(blocks[0].getChildren()).stream().filter(s -> "block1".equals(s.getName())).findFirst();
        assertTrue(block.isPresent());
    }
    
    @Test
    public void testGlobalScope() {
        var symbols = getSymbols(0);
        assertEquals(Set.of("define", "macro1", "macro2", "block1", "block2"), new HashSet<>(symbols));
    }

    
    @Test
    public void testInsideMacro1() throws BadLocationException {
        int offset = document.getLineOffset(document.findLine("ml1"));
        var symbols = getSymbols(offset);
        assertEquals(Set.of("define", "macro1", "ml1", "macro2", "block1", "block2"), new HashSet<>(symbols));
    }
    
    @Test
    public void testMacrosInsideMacro1() throws BadLocationException {
        int offset = document.getLineOffset(document.findLine("ml1"));
        var symbols = tree.getSymbolsInScope(offset, TreeObjectType.MACRO::equals);
        assertEquals(Set.of("macro1", "macro2"), new HashSet<>(symbols));
    }
    
    @Test
    public void testInsideBlock1() throws BadLocationException {
        int offset = document.getLineOffset(document.findLine("innerLoop1"));
        var symbols = getSymbols(offset);
        assertEquals(Set.of("define", "macro1", "macro2", "block1", "block2", "innerLoop1", "innerScope"), new HashSet<>(symbols));
    }
    
    @Test
    public void testInnerScope() throws BadLocationException {
        int offset = document.getLineOffset(document.findLine("innerLoop2"));
        var symbols = getSymbols(offset);
        assertEquals(Set.of("define", "macro1", "macro2", "block1", "block2", "innerLoop1", "innerScope", "innerLoop2"), new HashSet<>(symbols));
    }
    
    @Test
    public void testBeforeBlock2() throws BadLocationException {
        int offset = document.getLineOffset(document.findLine("block2") - 1);
        var symbols = getSymbols(offset);
        assertEquals(Set.of("define", "macro1", "macro2", "block1", "block2"), new HashSet<>(symbols));
    }
    
    @Test
    public void testInsideBlock2() throws BadLocationException {
        int offset = document.getLineOffset(document.findLine("innerLoop3"));
        var symbols = getSymbols(offset);
        assertEquals(Set.of("define", "macro1", "macro2","block1", "block2", "innerLoop3"), new HashSet<>(symbols));
    }

    private static class Document implements IDocument {
        
        private final String[] lines;
        private final int[] lineOffsets;
        
        private int requestedLine;
        
        public Document(String content) {
            lines = content.split("\\n");
            lineOffsets = new int[lines.length];
            int offset = 0;
            for (int i = 0; i < lines.length; i ++) {
                lines[i] = lines[i] + System.lineSeparator();
                lineOffsets[i] = offset;
                offset += lines[i].length();
            }
        }
        
        public int findLine(String substring) {
            for (int i = 0; i < lines.length; i ++) {
                if (lines[i].contains(substring)) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public char getChar(int offset) throws BadLocationException {
            return 0;
        }

        @Override
        public int getLength() {
            return 0;
        }

        @Override
        public String get() {
            return null;
        }

        @Override
        public String get(int offset, int length) throws BadLocationException {
            return lines[requestedLine];
        }

        @Override
        public void set(String text) {
            
        }

        @Override
        public void replace(int offset, int length, String text)
                throws BadLocationException {
        }

        @Override
        public void addDocumentListener(IDocumentListener listener) {
        }

        @Override
        public void removeDocumentListener(IDocumentListener listener) {
        }

        @Override
        public void addPrenotifiedDocumentListener(
                IDocumentListener documentAdapter) {
        }

        @Override
        public void removePrenotifiedDocumentListener(
                IDocumentListener documentAdapter) {
        }

        @Override
        public void addPositionCategory(String category) {
        }

        @Override
        public void removePositionCategory(String category)
                throws BadPositionCategoryException {
        }

        @Override
        public String[] getPositionCategories() {
            return null;
        }

        @Override
        public boolean containsPositionCategory(String category) {
            return false;
        }

        @Override
        public void addPosition(Position position) throws BadLocationException {
        }

        @Override
        public void removePosition(Position position) {
        }

        @Override
        public void addPosition(String category, Position position)
                throws BadLocationException, BadPositionCategoryException {
        }

        @Override
        public void removePosition(String category, Position position)
                throws BadPositionCategoryException {
        }

        @Override
        public Position[] getPositions(String category)
                throws BadPositionCategoryException {
            return null;
        }

        @Override
        public boolean containsPosition(String category, int offset,
                int length) {
            return false;
        }

        @Override
        public int computeIndexInCategory(String category, int offset)
                throws BadLocationException, BadPositionCategoryException {
            return 0;
        }

        @Override
        public void addPositionUpdater(IPositionUpdater updater) {
        }

        @Override
        public void removePositionUpdater(IPositionUpdater updater) {
        }

        @Override
        public void insertPositionUpdater(IPositionUpdater updater, int index) {
        }

        @Override
        public IPositionUpdater[] getPositionUpdaters() {
            return null;
        }

        @Override
        public String[] getLegalContentTypes() {
            return null;
        }

        @Override
        public String getContentType(int offset) throws BadLocationException {
            return null;
        }

        @Override
        public ITypedRegion getPartition(int offset)
                throws BadLocationException {
            return null;
        }

        @Override
        public ITypedRegion[] computePartitioning(int offset, int length)
                throws BadLocationException {
            return null;
        }

        @Override
        public void addDocumentPartitioningListener(
                IDocumentPartitioningListener listener) {
        }

        @Override
        public void removeDocumentPartitioningListener(
                IDocumentPartitioningListener listener) {
        }

        @Override
        public void setDocumentPartitioner(IDocumentPartitioner partitioner) {
        }

        @Override
        public IDocumentPartitioner getDocumentPartitioner() {
            return null;
        }

        @Override
        public int getLineLength(int line) throws BadLocationException {
            return lines[line].length();
        }

        @Override
        public int getLineOfOffset(int offset) throws BadLocationException {
            return 0;
        }

        @Override
        public int getLineOffset(int line) throws BadLocationException {
            requestedLine = line;
            return lineOffsets[line];
        }

        @Override
        public IRegion getLineInformation(int line)
                throws BadLocationException {
            return null;
        }

        @Override
        public IRegion getLineInformationOfOffset(int offset)
                throws BadLocationException {
            return null;
        }

        @Override
        public int getNumberOfLines() {
            return lines.length;
        }

        @Override
        public int getNumberOfLines(int offset, int length)
                throws BadLocationException {
            return 0;
        }

        @Override
        public int computeNumberOfLines(String text) {
            return 0;
        }

        @Override
        public String[] getLegalLineDelimiters() {
            return null;
        }

        @Override
        public String getLineDelimiter(int line) throws BadLocationException {
            return null;
        }

        @Override
        public int search(int startOffset, String findString,
                boolean forwardSearch, boolean caseSensitive, boolean wholeWord)
                throws BadLocationException {
            // TODO Auto-generated method stub
            return 0;
        }
        
    }
}
