package at.laplace.tmpxplugin.ui.debug;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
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

public class ListingSourceMap extends Parser {

    private static boolean VERBOSE = Boolean
            .getBoolean("at.laplace.tmpx.printSoureMap");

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

    private record FileContext(IFile file, int lastLine) {
    }

    public record MacroCallRange(int startAddress, int endAddress,
            int nextAddressAfterMacro, SourceLocation callSite) {
    }

    private record PendingMacro(int startAddress, int lastAddress,
            SourceLocation callSite) {
    }

    private record ActiveMacroExpansion(SourceLocation callSite,
            IFile macroFile, int expectedLineAfter, int expandedLines,
            int startAddress, int lastAddress) {
        ActiveMacroExpansion withAddress(int addr) {
            int start = (startAddress == -1) ? addr : startAddress;
            return new ActiveMacroExpansion(callSite, macroFile,
                    expectedLineAfter, expandedLines + 1, start, addr);
        }
    }

    public void parse(IFile lstFile, IFile rootAsmFile,
            Map<String, SymbolLocation> macrosByName) throws IOException {
        addressToLocation.clear();
        locationToAddresses.clear();
        macroCallRanges.clear();
        expansionToLocation.clear();

        List<String> lines = Files.readAllLines(lstFile.getLocation().toPath());
        Deque<FileContext> fileStack = new ArrayDeque<>();
        fileStack.push(new FileContext(rootAsmFile, 0));

        IFile pendingIncludeFile = null;
        ActiveMacroExpansion activeMacro = null;
        PendingMacro pendingMacro = null;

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

        for (String rawLine : lines) {
            scanner.setLine(rawLine);

            LstLine parsed = parseLstLineWithScanner(nextToken);
            if (parsed.lineNumber() == null) {
                continue;
            }

            int lineNum = parsed.lineNumber();
            Integer address = parsed.address();
            var macroName = parsed.macroName();

            FileContext current = fileStack.peek();

            // 1. Check if macro expansion has finished (only after >= 1
            // expanded line)
            if (activeMacro != null) {
                boolean returnedToCallerLine = activeMacro.expandedLines() > 0
                        && current.file().equals(activeMacro.callSite().file())
                        && lineNum == activeMacro.expectedLineAfter();
                boolean nextMacroStarted = macroName != null
                        && activeMacro.expandedLines() > 0;
                if (returnedToCallerLine || nextMacroStarted) {
                    if (activeMacro.startAddress() != -1) {
                        pendingMacro = new PendingMacro(
                                activeMacro.startAddress(),
                                activeMacro.lastAddress(),
                                activeMacro.callSite());
                    }
                    // Restore caller file context so subsequent lines keep
                    // screen.asm
                    while (fileStack.size() > 1 && !fileStack.peek().file()
                            .equals(activeMacro.callSite().file())) {
                        fileStack.pop();
                    }
                    if (fileStack.peek().file()
                            .equals(activeMacro.callSite().file())) {
                        fileStack.pop();
                        fileStack.push(
                                new FileContext(activeMacro.callSite().file(),
                                        activeMacro.callSite().lineNumber()));
                    }
                    activeMacro = null;
                }
            }

            // 2. Macro ended and we reached the next address -> close range
            if (pendingMacro != null && address != null) {
                macroCallRanges.add(new MacroCallRange(
                        pendingMacro.startAddress(), pendingMacro.lastAddress(),
                        address, pendingMacro.callSite()));
                pendingMacro = null;
            }

            // 3. Include handling (only outside active macro expansion)
            if (activeMacro == null) {
                if (pendingIncludeFile != null) {
                    fileStack.push(new FileContext(pendingIncludeFile, 0));
                    pendingIncludeFile = null;
                } else {
                    while (fileStack.size() > 1
                            && lineNum <= fileStack.peek().lastLine()) {
                        fileStack.pop();
                    }
                }
                current = fileStack.peek();
                fileStack.pop();
                fileStack.push(new FileContext(current.file(), lineNum));
            }

            // 4. Macro call (#macroName)
            if (activeMacro == null && macroName != null) {
                SymbolLocation macroDef = macrosByName.get(macroName);
                SourceLocation callSite = new SourceLocation(current.file(),
                        lineNum);
                IFile macroFile = (macroDef != null) ? macroDef.file()
                        : current.file();
                activeMacro = new ActiveMacroExpansion(callSite, macroFile,
                        lineNum + 1, 0, -1, -1);
                continue;
            }

            // 5. Map addresses
            if (address != null) {
                if (activeMacro != null) {
                    SourceLocation callSite = activeMacro.callSite();
                    // Call-Site for standard view (e.g., main.asm:12)
                    addressToLocation.putIfAbsent(address, callSite);
                    // Expansion line for Step-Into view (e.g., table.inc:4/5)
                    expansionToLocation.putIfAbsent(address, new SourceLocation(
                            activeMacro.macroFile(), lineNum));

                    activeMacro = activeMacro.withAddress(address);

                    locationToAddresses
                            .computeIfAbsent(callSite.file(),
                                    f -> new TreeMap<>())
                            .computeIfAbsent(callSite.lineNumber(),
                                    l -> new ArrayList<>())
                            .add(address);
                } else {
                    SourceLocation loc = new SourceLocation(current.file(),
                            lineNum);
                    addressToLocation.putIfAbsent(address, loc);

                    locationToAddresses
                            .computeIfAbsent(current.file(),
                                    f -> new TreeMap<>())
                            .computeIfAbsent(lineNum, l -> new ArrayList<>())
                            .add(address);
                }
            }

            var includePath = parsed.includePath();
            if (includePath != null) {
                IFile includedFile = resolveIncludeFile(current.file(),
                        rootAsmFile, includePath);
                if (includedFile != null) {
                    pendingIncludeFile = includedFile;
                }
            }
        }

        if (activeMacro != null && activeMacro.startAddress() != -1) {
            pendingMacro = new PendingMacro(activeMacro.startAddress(),
                    activeMacro.lastAddress(), activeMacro.callSite());
        }

        if (pendingMacro != null) {
            macroCallRanges.add(new MacroCallRange(pendingMacro.startAddress(),
                    pendingMacro.lastAddress(), pendingMacro.lastAddress(),
                    pendingMacro.callSite()));
        }

        if (VERBOSE) {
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
                System.out.format("address=%04X, line=%d, file=%s%n", address,
                        loc.lineNumber, loc.file);
            });
        }
    }

    private record LstLine(Integer lineNumber, Integer address,
            boolean isMacroCall, String macroName, String includePath) {
    }

    private LstLine parseLstLineWithScanner(Supplier<Token> nextToken) {
        Token token = nextToken.get();
        if (token == null || token.type != TokenType.LINE_NUMBER) {
            return new LstLine(null, null, false, null, null);
        }
        var value = token.text.trim();
        Integer lineNumber = value.isEmpty() ? null : Integer.parseInt(value);

        token = nextToken.get();
        Integer address = null;
        if (token != null && token.type == TokenType.ADDRESS) {
            value = token.text.trim();
            address = value.isEmpty() ? null : Integer.parseInt(value, 16);
            token = nextToken.get();

            for (int i = 0; i < 4 && token != null
                    && token.type == TokenType.VALUE; i++) {
                token = nextToken.get();
            }
        }

        if (token != null && token.type == TokenType.LABEL) {
            token = nextToken.get();
        }

        if (token != null && token.type == TokenType.MACRO_CALL) {
            String rawName = token.text.trim();
            String macroName = rawName.substring(1);
            return new LstLine(lineNumber, address, true, macroName, null);
        }

        if (token != null && token.type == TokenType.DIRECTIVE
                && Directives.INLCUDE.equals(token.text)) {
            Token argToken = nextToken.get();
            if (argToken != null && argToken.type == TokenType.STRING) {
                value = argToken.text;
                String path = value.substring(1, value.length() - 1);
                return new LstLine(lineNumber, address, false, null, path);
            }
        }

        return new LstLine(lineNumber, address, false, null, null);
    }

    private IFile resolveIncludeFile(IFile currentFile, IFile rootAsmFile,
            String relativePath) {
        // 1. Relative to folder of current file (e.g.,
        // "includes/basicheader.inc")
        IPath relToCurrent = currentFile.getParent().getFullPath()
                .append(new Path(relativePath));
        IFile candidate = currentFile.getWorkspace().getRoot()
                .getFile(relToCurrent);
        if (candidate.exists()) {
            return candidate;
        }

        // 2. Relative to folder of main asm file
        IPath relToRootAsm = rootAsmFile.getParent().getFullPath()
                .append(new Path(relativePath));
        candidate = rootAsmFile.getWorkspace().getRoot().getFile(relToRootAsm);
        if (candidate.exists()) {
            return candidate;
        }

        // 3. Relative to project folder
        candidate = rootAsmFile.getProject().getFile(new Path(relativePath));
        if (candidate.exists()) {
            return candidate;
        }

        return null;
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