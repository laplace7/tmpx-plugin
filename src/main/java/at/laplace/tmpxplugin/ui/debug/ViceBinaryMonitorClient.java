package at.laplace.tmpxplugin.ui.debug;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class ViceBinaryMonitorClient implements AutoCloseable {

    // VICE Binary Monitor Constants (API v2)
    private static final byte STX = 0x02;
    private static final byte API_VERSION = 0x02;
    private static final int EVENT_REQUEST_ID = 0xffffffff;

    // Command IDs
    public static final byte CMD_MEMORY_GET = 0x01;
    public static final byte CMD_CHECKPOINT_GET = 0x11;
    public static final byte CMD_CHECKPOINT_SET = 0x12;
    public static final byte CMD_CHECKPOINT_DELETE = 0x13;
    public static final byte CMD_REGISTERS_GET = 0x31;
    public static final byte CMD_ADVANCE_INSTRUCTIONS = 0x71;
    public static final byte CMD_EXECUTE_UNTIL_RETURN = 0x73;
    public static final byte CMD_PING = (byte) 0x81;
    public static final byte CMD_EXIT = (byte) 0xaa;
    public static final byte CMD_QUIT = (byte) 0xbb;
    public static final byte CMD_AUTOSTART = (byte) 0xdd;

    // Event Response Types
    public static final byte RESP_CHECKPOINT_INFO = 0x11;
    public static final byte RESP_REGISTER_INFO = 0x31;
    public static final byte RESP_STOPPED = 0x62;
    public static final byte RESP_RESUMED = 0x63;

    public record CpuRegisters(int pc, int a, int x, int y, int sp, int sr) {
    }

    public record ViceResponse(byte responseType, byte errorCode, byte[] body) {
    }

    private final Socket socket;
    private final DataInputStream in;
    private final OutputStream out;
    private final Thread readerThread;
    private final AtomicInteger requestIdGenerator = new AtomicInteger(1);
    private final Map<Integer, CompletableFuture<ViceResponse>> pendingRequests = new ConcurrentHashMap<>();

    private Consumer<Integer> onStoppedListener;
    private Runnable onResumedListener;
    private volatile boolean running = true;

    public ViceBinaryMonitorClient(String host, int port) throws IOException {
        this.socket = new Socket(host, port);
        this.in = new DataInputStream(
                new BufferedInputStream(socket.getInputStream()));
        this.out = new BufferedOutputStream(socket.getOutputStream());

        this.readerThread = new Thread(this::readLoop,
                "VICE-Binary-Monitor-Reader");
        this.readerThread.setDaemon(true);
        this.readerThread.start();
    }

    public void setOnStoppedListener(Consumer<Integer> listener) {
        this.onStoppedListener = listener;
    }

    public void setOnResumedListener(Runnable listener) {
        this.onResumedListener = listener;
    }

    // --- High-Level Debug Commands ---

    /** Starts .prg-file via VICE autostart (Load & Run). */
    public CompletableFuture<ViceResponse> autostart(String filePath,
            boolean runAfterLoad) {
        byte[] pathBytes = filePath.getBytes(StandardCharsets.UTF_8);
        ByteBuffer buf = ByteBuffer.allocate(1 + 2 + 1 + pathBytes.length)
                .order(ByteOrder.LITTLE_ENDIAN);
        buf.put((byte) (runAfterLoad ? 1 : 0)); // 1 = run, 0 = load only
        buf.putShort((short) 0); // File index in D64/T64 (0 for PRG)
        buf.put((byte) pathBytes.length);
        buf.put(pathBytes);
        return sendCommand(CMD_AUTOSTART, buf.array());
    }

    /**
     * Sets Execution-Breakpoint at 6502-address and returns VICE-Checkpoint-ID.
     */
    public CompletableFuture<Integer> setExecutionBreakpoint(int address) {
        // System.out.format("setExecutionBreakpoint $%04X%n", address);
        ByteBuffer buf = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        buf.putShort((short) address); // Start address
        buf.putShort((short) address); // End address
        buf.put((byte) 1); // Stop execution when hit (1 = true)
        buf.put((byte) 1); // Enabled (1 = true)
        buf.put((byte) 0x04); // CPU Operation: 0x04 = EXEC (0x01 = LOAD, 0x02 =
                              // STORE)
        buf.put((byte) 0); // Temporary (0 = false)

        return sendCommand(CMD_CHECKPOINT_SET, buf.array()).thenApply(resp -> {
            ByteBuffer r = ByteBuffer.wrap(resp.body())
                    .order(ByteOrder.LITTLE_ENDIAN);
            return r.getInt(); // Checkpoint-ID
        });
    }

    /** Clear breakpoint by VICE-checkpoint-ID. */
    public CompletableFuture<ViceResponse> deleteBreakpoint(int checkpointId) {
        ByteBuffer buf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(checkpointId);
        return sendCommand(CMD_CHECKPOINT_DELETE, buf.array());
    }

    public CompletableFuture<Integer> setTemporaryExecutionBreakpoint(int address) {
        // System.out.format("setTemporaryExecutionBreakpoint $%04X%n", address);
        // Prüfe ggf. das exakte Binary-Monitor-v2-Layout deiner VICE-Version
        // (je nach VICE-Build: memspace-Byte am Ende / anderes Byte-Offset)
        ByteBuffer buf = ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN);
        buf.putShort((short) address); // start address
        buf.putShort((short) address); // end address
        buf.put((byte) 1);            // stop when hit
        buf.put((byte) 1);            // enabled
        buf.put((byte) 0x04);         // CPU operation: EXEC
        buf.put((byte) 1);            // temporary
        buf.put((byte) 0);            // memspace (0 = computer)

        return sendCommand(CMD_CHECKPOINT_SET, buf.array()).thenApply(resp -> {
            if (resp.errorCode() != 0 || resp.body().length < 4) {
                throw new IllegalStateException("CHECKPOINT_SET failed: err="
                        + resp.errorCode() + ", len=" + resp.body().length);
            }
            ByteBuffer r = ByteBuffer.wrap(resp.body()).order(ByteOrder.LITTLE_ENDIAN);
            return r.getInt();
        });
    }

    /**
     * Step Into (stepOver = false) oder Step Over (stepOver = true, step over
     * JSR).
     */
    public CompletableFuture<ViceResponse> step(boolean stepOver) {
        // System.out.format("step %s%n", stepOver ? "over" : "");
        ByteBuffer buf = ByteBuffer.allocate(3).order(ByteOrder.LITTLE_ENDIAN);
        buf.put((byte) (stepOver ? 1 : 0));
        buf.putShort((short) 1); // 1 Instruktion
        return sendCommand(CMD_ADVANCE_INSTRUCTIONS, buf.array());
    }

    public CompletableFuture<ViceResponse> stepReturn() {
        // System.out.format("step return%n");
        // run until rts/rti
        return sendCommand(CMD_EXECUTE_UNTIL_RETURN, new byte[0]);
    }

    public CompletableFuture<ViceResponse> resume() {
        // System.out.format("resume%n");
        return sendCommand(CMD_EXIT, new byte[0]);
    }

    /**
     * Suspend: Pausiert die CPU (jeder beliebige Command pausiert VICE, PING
     * ist minimal).
     */
    public CompletableFuture<ViceResponse> suspend() {
        // System.out.format("suspend%n");
        return sendCommand(CMD_PING, new byte[0]);
    }
    
    public CompletableFuture<ViceResponse> quit() {
        // System.out.format("quit%n");
        return sendCommand(CMD_QUIT, new byte[0]);
    }

    /** Liest einen Speicherbereich aus dem Main-Memory (memspace = 0). */
    public CompletableFuture<byte[]> getMemory(int startAddress,
            int endAddress) {
        ByteBuffer buf = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        buf.put((byte) 0); // Side effects (0 = false)
        buf.putShort((short) startAddress);
        buf.putShort((short) endAddress);
        buf.put((byte) 0); // Memspace: 0 = Main Memory
        buf.putShort((short) 0); // Bank ID: 0 = Default

        return sendCommand(CMD_MEMORY_GET, buf.array())
                .thenApply(resp -> {
            ByteBuffer r = ByteBuffer.wrap(resp.body())
                    .order(ByteOrder.LITTLE_ENDIAN);
            int len = Short.toUnsignedInt(r.getShort());
            byte[] data = new byte[len];
            r.get(data);
            return data;
        });
    }

    /** Query actual 6502-CPU-registers (memspace = 0). */
    public CompletableFuture<CpuRegisters> getRegisters() {
        return sendCommand(CMD_REGISTERS_GET, new byte[] { 0x00 })
                .thenApply(resp -> {
                    ByteBuffer r = ByteBuffer.wrap(resp.body())
                            .order(ByteOrder.LITTLE_ENDIAN);
                    int count = Short.toUnsignedInt(r.getShort());
                    int pc = 0, a = 0, x = 0, y = 0, sp = 0, sr = 0;

                    for (int i = 0; i < count; i++) {
                        int itemSize = Byte.toUnsignedInt(r.get());
                        int regId = Byte.toUnsignedInt(r.get());
                        int val = (itemSize == 3)
                                ? Short.toUnsignedInt(r.getShort())
                                : Byte.toUnsignedInt(r.get());

                        // Standard VICE 6510 Register-IDs (0=A, 1=X, 2=Y, 3=PC,
                        // 4=SP, 5=FL/SR)
                        switch (regId) {
                        case 0 -> a = val;
                        case 1 -> x = val;
                        case 2 -> y = val;
                        case 3 -> pc = val;
                        case 4 -> sp = val;
                        case 5 -> sr = val;
                        }
                    }
                    return new CpuRegisters(pc, a, x, y, sp, sr);
                });
    }

    // --- Low-Level Protocol Handling ---

    public synchronized CompletableFuture<ViceResponse> sendCommand(
            byte commandId, byte[] body) {
        int reqId = requestIdGenerator.getAndIncrement();
        // System.out.format("send command %02x requestId %d %n", commandId, reqId);
        CompletableFuture<ViceResponse> future = new CompletableFuture<>();
        pendingRequests.put(reqId, future);

        try {
            ByteBuffer header = ByteBuffer.allocate(11)
                    .order(ByteOrder.LITTLE_ENDIAN);
            header.put(STX);
            header.put(API_VERSION);
            header.putInt(body.length);
            header.putInt(reqId);
            header.put(commandId);

            out.write(header.array());
            if (body.length > 0) {
                out.write(body);
            }
            out.flush();
        } catch (IOException e) {
            pendingRequests.remove(reqId);
            future.completeExceptionally(e);
        }
        return future;
    }

    private void readLoop() {
        try {
            byte[] headerBytes = new byte[12];
            while (running) {
                in.readFully(headerBytes);
                ByteBuffer header = ByteBuffer.wrap(headerBytes)
                        .order(ByteOrder.LITTLE_ENDIAN);

                byte stx = header.get();
                byte version = header.get();
                int bodyLength = header.getInt();
                byte responseType = header.get();
                byte errorCode = header.get();
                int requestId = header.getInt();
                // System.out.format("response type %02x, requestId %02x %n", responseType, requestId);

                if (stx != STX || version != API_VERSION) {
                    throw new IOException(
                            "Invalid VICE Binary Monitor packet header");
                }

                byte[] body = new byte[bodyLength];
                if (bodyLength > 0) {
                    in.readFully(body);
                }

                if (requestId == EVENT_REQUEST_ID) {
                    handlePushEvent(responseType, body);
                } else {
                    CompletableFuture<ViceResponse> future = pendingRequests
                            .remove(requestId);
                    if (future != null) {
                        future.complete(new ViceResponse(responseType,
                                errorCode, body));
                    }
                }
            }
        } catch (IOException e) {
            if (running) {
                pendingRequests.values()
                        .forEach(f -> f.completeExceptionally(e));
                pendingRequests.clear();
            }
        }
    }

    private void handlePushEvent(byte responseType, byte[] body) {
        if (responseType == RESP_STOPPED && body.length >= 2) {
            int pc = Short.toUnsignedInt(ByteBuffer.wrap(body)
                    .order(ByteOrder.LITTLE_ENDIAN).getShort());
            if (onStoppedListener != null) {
                onStoppedListener.accept(pc);
            }
        } else if (responseType == RESP_RESUMED) {
            if (onResumedListener != null) {
                onResumedListener.run();
            }
        }
    }

    @Override
    public void close() {
        running = false;
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
    
    public boolean isRunning() {
        return running;
    }
}
