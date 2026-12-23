package app.simplepdfmerger;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** The few functions of Windows that Java does not offer. */
final class Windows {
    static final int ES_CONTINUOUS = 0x80000000, ES_SYSTEM_REQUIRED = 1;
    /** FOLDERID_Downloads, {374DE290-123F-4565-9164-39C4925E467B} */
    private static final byte[] DOWNLOADS = {(byte) 0x90, (byte) 0xE2, 0x4D, 0x37, 0x3F, 0x12, 0x65, 0x45, (byte) 0x91, 0x64, 0x39, (byte) 0xC4, (byte) 0x92, 0x5E, 0x46, 0x7B};

    private Windows() {}

    private static MethodHandle function(String library, String name, FunctionDescriptor type) {
        return Linker.nativeLinker().downcallHandle(SymbolLookup.libraryLookup(library, Arena.global()).find(name).orElseThrow(), type);
    }

    /** Tells Windows whether this thread needs the computer to stay awake. */
    static void setThreadExecutionState(int flags) throws Throwable {
        MethodHandle call = function("kernel32", "SetThreadExecutionState", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
        if ((int) call.invokeExact(flags) == 0) throw new IllegalStateException("SetThreadExecutionState failed");
    }

    /** The Downloads folder, also if the user moved it to another drive. */
    static Path downloads() throws Throwable {
        MethodHandle find = function("shell32", "SHGetKnownFolderPath",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        MethodHandle free = function("ole32", "CoTaskMemFree", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment id = arena.allocateFrom(ValueLayout.JAVA_BYTE, DOWNLOADS), result = arena.allocate(ValueLayout.ADDRESS);
            int error = (int) find.invokeExact(id, 0, MemorySegment.NULL, result);
            MemorySegment text = result.get(ValueLayout.ADDRESS, 0);
            try { return error != 0 ? null : Path.of(text.reinterpret(Long.MAX_VALUE).getString(0, StandardCharsets.UTF_16LE)); }
            finally { free.invokeExact(text); }
        }
    }
}
