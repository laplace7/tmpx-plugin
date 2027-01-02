package at.laplace.tmpxplugin.ui.debug;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeMap;
import java.util.function.Supplier;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Path;

import at.laplace.tmpxplugin.Directives;
import at.laplace.tmpxplugin.scanner.ITokenFactory;
import at.laplace.tmpxplugin.scanner.Parser;
import at.laplace.tmpxplugin.scanner.ReuseTokenFactory;
import at.laplace.tmpxplugin.scanner.StringScanner;
import at.laplace.tmpxplugin.scanner.TmpScanner;
import at.laplace.tmpxplugin.scanner.Token;
import at.laplace.tmpxplugin.scanner.TokenType;
import at.laplace.tmpxplugin.symbols.SymbolLocation;
import at.laplace.tmpxplugin.ui.properties.ProjectPropertyHelper;

public class ListingSourceMap extends Parser {

    private static boolean VERBOSE = Boolean
            .getBoolean("at.laplace.tmpx.printSoureMap");

    private static class FileContext {
        final FileContext parent;
        IFile file;
        int lastLine;

        public FileContext(IFile file, int lastLine) {
            this(null, file, lastLine);
        }
        
        public FileContext(FileContext parent, IFile file, int lastLine) {
            this.parent = parent;
            this.file = file;
            this.lastLine = lastLine;
        }

    }
    
    private static class MacroExpansionContext extends FileContext {
        boolean hasAddress;
        // address of first instruction
        int startAddress;
        // address of last instruction
        int endAddress;
        // address of instruction after last instruction
        int addressAfter;
        // the call site line of the macro expansion
        int callLine;
        
        public MacroExpansionContext(FileContext parent, IFile file, int lastLine) {
            super(parent, file, lastLine);
            if (parent != null) {
                this.callLine = parent.lastLine;
            }
        }

    }

    private record LstLine(Integer lineNumber, Integer address, int size,
            boolean isMacroCall, String macroName, String includePath) {
    }

    public record MacroCallRange(int startAddress, int endAddress,
            int nextAddressAfterMacro, SourceLocation callSite) {
    }

    public record SourceLocation(IFile file, int lineNumber) {
        @Override
        public final String toString() {
            return "%s [%d]".formatted(file.toString(), lineNumber);
        }
    }
    
    // Forward lookup: 6502-Adresse -> File and Line Number
    private final Map<Integer, SourceLocation> addressToLocation = new HashMap<>();

    // Backward lookup: File -> (Line Number -> List of addresses)
    private final Map<IFile, TreeMap<Integer, List<Integer>>> locationToAddresses = new HashMap<>();

    private final List<MacroCallRange> macroCallRanges = new ArrayList<>();

    private final Map<Integer, SourceLocation> expansionToLocation = new HashMap<>();

    private FileContext fileStack;

    public void parse(IFile lstFile, IFile rootAsmFile,
            Map<String, SymbolLocation> macrosByName) throws IOException {
        addressToLocation.clear();
        locationToAddresses.clear();
        macroCallRanges.clear();
        expansionToLocation.clear();

        List<String> lines = Files.readAllLines(lstFile.getLocation().toPath());
        fileStack = new FileContext(rootAsmFile, 0);

        var scanner = new StringScanner();
        ITokenFactory<Token> tokenFactory = new ReuseTokenFactory();
        var tokenizer = new TmpScanner<Token>(tokenFactory);
        Supplier<Token> nextToken = () -> {
            var t = tokenizer.scanSymbolFile(scanner);
            if (t.type == TokenType.WHITESPACE) {
                t = tokenizer.scanSymbolFile(scanner);
            }
            return t;
        };

        int listFileLineNumber = 0;
        for (String rawLine : lines) {
            listFileLineNumber++;
            scanner.setLine(rawLine);

            LstLine parsed = parseLstLineWithScanner(nextToken);
            if (parsed.lineNumber() == null) {
                continue;
            }

            int lineNum = parsed.lineNumber();
            Integer address = parsed.address();
            int size = parsed.size();

            if (VERBOSE) {
                System.out.format("%d: lineNum %d, address %04X, size: %d, ", listFileLineNumber, lineNum, address, size);
            }
            
            updateFileContext(lineNum, lstFile, listFileLineNumber);
            var current = fileStack;
            
            if (VERBOSE) {
                System.out.format("file='%s'%n", current.file);
            }
            if (address != null) {
                updateAddress(address, size);
                recordLocations(lineNum, address);
            }

            var macroName = parsed.macroName();
            if (macroName != null) {
                trackMacroCall(macroName, lstFile, listFileLineNumber, macrosByName);
            }

            var includePath = parsed.includePath();
            if (includePath != null) {
                trackIncludeFile(includePath, rootAsmFile, lstFile, listFileLineNumber);
            }
        }
        
        for (; fileStack != null; fileStack = fileStack.parent) {
            if (fileStack instanceof MacroExpansionContext macroExp) {
                closeMacroExpansion(macroExp);
            }
        }

        if (VERBOSE) {
            printDebugInfo();
        }
    }

    private LstLine parseLstLineWithScanner(Supplier<Token> nextToken) {
        Token token = nextToken.get();
        if (token == null || token.type != TokenType.LINE_NUMBER) {
            return new LstLine(null, null, 0, false, null, null);
        }
        var value = token.text.trim();
        Integer lineNumber = value.isEmpty() ? null : Integer.parseInt(value);

        token = nextToken.get();
        Integer address = null;
        int size = 0;
        if (token != null && token.type == TokenType.ADDRESS) {
            value = token.text.trim();
            address = value.isEmpty() ? null : Integer.parseInt(value, 16);
            token = nextToken.get();

            for (int i = 0; i < 4 && token != null
                    && token.type == TokenType.VALUE; i++) {
                if (!token.text.isEmpty()) {
                    size ++;
                }
                token = nextToken.get();
            }
        }

        if (token != null && token.type == TokenType.LABEL) {
            token = nextToken.get();
        }

        if (token != null && token.type == TokenType.MACRO_CALL) {
            String rawName = token.text.trim();
            String macroName = rawName.substring(1);
            return new LstLine(lineNumber, address, size, true, macroName, null);
        }

        if (token != null && token.type == TokenType.DIRECTIVE
                && Directives.INCLUDE.equals(token.text)) {
            Token argToken = nextToken.get();
            if (argToken != null && argToken.type == TokenType.STRING) {
                value = argToken.text;
                String path = value.substring(1, value.length() - 1);
                return new LstLine(lineNumber, address, size, false, null, path);
            }
        }

        return new LstLine(lineNumber, address, size, false, null, null);
    }

    private void updateFileContext(int lineNum, IFile lstFile, int listFileLineNumber) {
        var current = fileStack;
        while(true) {
            current.lastLine++;
            if (current.lastLine + 1 == lineNum
                    && fileStack.parent == null) {
                // Workaround for missing line containing .end directive
                current.lastLine ++;
                break;
            }
            
            // close nested file?
            if (lineNum != current.lastLine) {
                if (current instanceof MacroExpansionContext macroExp && macroExp.hasAddress) {
                    closeMacroExpansion(macroExp);
                }

                fileStack = fileStack.parent;
                if (fileStack == null) {
                    throw new IllegalStateException(
                            unhandled(lstFile, listFileLineNumber));
                }
                current = fileStack;
            } else {
                // still inside current file
                break;
            }
        }
    }
    
    private void closeMacroExpansion(MacroExpansionContext context) {
            var start = context.startAddress;
            var end = context.endAddress;
            var nextAddressAfterMacro = context.addressAfter;
            var caller = context.parent;
            var callSite = new SourceLocation(caller.file,
                    context.callLine);
            var range = new MacroCallRange(start, end, nextAddressAfterMacro,
                    callSite);
            macroCallRanges.add(range);
    }
    
    private void updateAddress(int address, int size) {
        var current = fileStack;
        do {
            if (current instanceof MacroExpansionContext macroExp) {
                if (!macroExp.hasAddress) {
                    macroExp.hasAddress = true;
                    macroExp.startAddress = address;
                }
                macroExp.endAddress = address;
                macroExp.addressAfter = address + size;
            }
            current = current.parent;
        } while (current != null);
    }

    private void recordLocations(int lineNum,
            int address) {
        var current = fileStack;
        if (current instanceof MacroExpansionContext) {
            var caller = current.parent;
            var callSite = new SourceLocation(caller.file,
                    caller.lastLine);
            addressToLocation.putIfAbsent(address, callSite);

            var expansionLoc = new SourceLocation(current.file,
                    lineNum);
            expansionToLocation.putIfAbsent(address, expansionLoc);

            locationToAddresses
                    .computeIfAbsent(callSite.file(),
                            f -> new TreeMap<>())
                    .computeIfAbsent(callSite.lineNumber(),
                            l -> new ArrayList<>())
                    .add(address);

        } else {
            var loc = new SourceLocation(current.file, lineNum);
            addressToLocation.putIfAbsent(address, loc);

            locationToAddresses
                    .computeIfAbsent(current.file, f -> new TreeMap<>())
                    .computeIfAbsent(lineNum, l -> new ArrayList<>())
                    .add(address);
        }
    }
    
    private void trackMacroCall(String macroName, IFile lstFile, int listFileLineNumber, Map<String, SymbolLocation> macrosByName) {
        SymbolLocation macroDef = macrosByName.get(macroName);
        if (macroDef == null) {
            throw new IllegalStateException(
                    "%s [%d]: File containing macro '%s' not found in project!"
                            .formatted(lstFile, listFileLineNumber, macroName));
        }
        fileStack = new MacroExpansionContext(fileStack, macroDef.file(),
                macroDef.line() + 1);
    }
    
    private void trackIncludeFile(String includePath, IFile rootAsmFile, IFile lstFile,
            int listFileLineNumber) {
        var current = fileStack;
        IFile includedFile = resolveIncludeFile(current.file,
                rootAsmFile, includePath);
        if (includedFile == null) {
            throw new IllegalStateException(
                    "%s [%d]: Include file '%s' not found in project!"
                            .formatted(lstFile, listFileLineNumber, includePath));
        }
        fileStack = new FileContext(fileStack, includedFile, 0);
    }

    private IFile resolveIncludeFile(IFile currentFile, IFile rootAsmFile,
            String includeFile) {
        // 1. Relative to folder of current file (e.g.,
        // "includes/basicheader.inc")
        var relativePath = new Path(includeFile);
        IPath relToCurrent = currentFile.getParent().getFullPath()
                .append(relativePath);
        IFile candidate = currentFile.getWorkspace().getRoot()
                .getFile(relToCurrent);
        if (candidate.exists()) {
            return candidate;
        }

        // 2. Relative to folder of main asm file
        IPath relToRootAsm = rootAsmFile.getParent().getFullPath()
                .append(relativePath);
        candidate = rootAsmFile.getWorkspace().getRoot().getFile(relToRootAsm);
        if (candidate.exists()) {
            return candidate;
        }

        // 3. Relative to project folder
        var project = rootAsmFile.getProject();
        candidate = project.getFile(relativePath);
        if (candidate.exists()) {
            return candidate;
        }
        
        // 4. Relative to source folder
        var store = ProjectPropertyHelper.getStore(project);
        var sourceFolder = ProjectPropertyHelper.getSourceFolder(project, store);
        candidate = sourceFolder.getFile(relativePath);
        if (candidate.exists()) {
            return candidate;
        }
        return null;
    }

    private void printDebugInfo() {
        System.out.println("addressToLocation");
        addressToLocation.keySet().stream().sorted().forEach(address -> {
            System.out.format("%04x %s%n", address,
                    addressToLocation.get(address));
        });
        System.out.println();
        System.out.println("macroCallRanges");
        macroCallRanges.stream().forEach(m -> {
            System.out.format(
                    "start=%04x, end=%04x, nextAfter=%04x, callSite=%s [%d]%n",
                    m.startAddress, m.endAddress, m.nextAddressAfterMacro,
                    m.callSite.file, m.callSite.lineNumber);
        });
        System.out.println();
        System.out.println("expansionToLocation");
        expansionToLocation.entrySet().stream()
                .sorted((a, b) -> a.getKey().compareTo(b.getKey()))
                .forEach(entry -> {
                    var address = entry.getKey();
                    var loc = entry.getValue();
                    System.out.format("address=%04X, line=%d, file=%s%n",
                            address, loc.lineNumber, loc.file);
                });
    }
    
    private static String unhandled(IFile lstFile, int line) {
        return "%s [%d]: Cannot handle line in list file!".formatted(lstFile, line);
    }

    public OptionalInt getMacroStepOverTarget(int pc) {
        for (MacroCallRange range : macroCallRanges) {
            if (pc == range.startAddress()) {
                return OptionalInt.of(range.nextAddressAfterMacro());
            }
        }
        return OptionalInt.empty();
    }

    public boolean isInsideMacro(int pc) {
        for (MacroCallRange range : macroCallRanges) {
            if (pc >= range.startAddress() && pc <= range.endAddress()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Debugger: Which source code line corresponds to current program counter?
     */
    public SourceLocation getLocationForAddress(int pc) {
        return addressToLocation.get(pc);
    }

    /**
     * For breakpoints: Which address(es) belong to a line (or the next line of
     * code)?
     */
    public List<Integer> getAddressesForLine(IFile file, int lineNumber) {
        TreeMap<Integer, List<Integer>> lineMap = locationToAddresses.get(file);
        if (lineMap == null) {
            return Collections.emptyList();
        }
        // ceilingEntry matches the exact line or next code line (e.g.,
        // breakpoint on a comment)
        Map.Entry<Integer, List<Integer>> entry = lineMap
                .ceilingEntry(lineNumber);
        return entry != null ? entry.getValue() : Collections.emptyList();
    }

    public SourceLocation getExpansionLocationForAddress(int pc) {
        return expansionToLocation.get(pc);
    }

    public OptionalInt getMacroEndTarget(int pc) {
        for (MacroCallRange range : macroCallRanges) {
            if (pc >= range.startAddress() && pc <= range.endAddress()) {
                return OptionalInt.of(range.nextAddressAfterMacro());
            }
        }
        return OptionalInt.empty();
    }
}
