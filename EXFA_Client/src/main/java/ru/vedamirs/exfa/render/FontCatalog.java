package ru.vedamirs.exfa.render;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FreeType;

public final class FontCatalog {
    public static final String STANDARD = "Стандарт";

    private static volatile boolean started;
    private static volatile boolean ready;
    private static volatile List<Choice> choices = List.of(new Choice(STANDARD, null));

    private FontCatalog() {
    }

    public record Choice(String name, Path path) {
    }

    public static void start() {
        if (started) {
            return;
        }
        started = true;
        Thread thread = new Thread(FontCatalog::scan, "exfa-fonts");
        thread.setDaemon(true);
        thread.start();
    }

    public static boolean ready() {
        return ready;
    }

    public static List<Choice> choices() {
        return choices;
    }

    public static Path path(String name) {
        if (name == null || name.isBlank() || STANDARD.equals(name)) {
            return null;
        }
        for (Choice choice : choices) {
            if (choice.name.equals(name)) {
                return choice.path;
            }
        }
        return null;
    }

    private static void scan() {
        Map<String, Candidate> found = new HashMap<>();
        long library = 0L;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer created = stack.mallocPointer(1);
            if (FreeType.FT_Init_FreeType(created) != 0) {
                ready = true;
                return;
            }
            library = created.get(0);
        }
        try {
            for (Path dir : directories()) {
                if (!Files.isDirectory(dir)) {
                    continue;
                }
                try (var files = Files.list(dir)) {
                    for (Path file : files.toList()) {
                        inspect(library, file, found);
                    }
                } catch (IOException exception) {
                    // This folder is unreadable. The other folders still count.
                }
            }
        } catch (RuntimeException exception) {
            // The scan stops, and the standard font stays available.
        } finally {
            if (library != 0L) {
                FreeType.FT_Done_FreeType(library);
            }
        }
        List<Choice> listed = new ArrayList<>();
        listed.add(new Choice(STANDARD, null));
        found.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().toLowerCase(Locale.ROOT)))
                .forEach(entry -> listed.add(new Choice(entry.getKey(), entry.getValue().path)));
        choices = List.copyOf(listed);
        ready = true;
    }

    private static List<Path> directories() {
        List<Path> dirs = new ArrayList<>();
        String windows = System.getenv("WINDIR");
        if (windows != null && !windows.isBlank()) {
            dirs.add(Path.of(windows, "Fonts"));
        }
        String local = System.getenv("LOCALAPPDATA");
        if (local != null && !local.isBlank()) {
            dirs.add(Path.of(local, "Microsoft", "Windows", "Fonts"));
        }
        return dirs;
    }

    private static void inspect(long library, Path file, Map<String, Candidate> found) {
        String filename = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!filename.endsWith(".ttf") && !filename.endsWith(".otf") && !filename.endsWith(".ttc")) {
            return;
        }
        try {
            if (Files.size(file) < 1024 || Files.size(file) > 40L * 1024L * 1024L) {
                return;
            }
            byte[] data = Files.readAllBytes(file);
            ByteBuffer buffer = MemoryUtil.memAlloc(data.length);
            try {
                buffer.put(data).flip();
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    PointerBuffer facePtr = stack.mallocPointer(1);
                    if (FreeType.FT_New_Memory_Face(library, buffer, 0L, facePtr) != 0) {
                        return;
                    }
                    FT_Face face = FT_Face.create(facePtr.get(0));
                    try {
                        if (FreeType.FT_Get_Char_Index(face, 0x0410) == 0 || FreeType.FT_Get_Char_Index(face, 0x0440) == 0) {
                            return;
                        }
                        String family = face.family_nameString();
                        if (family == null || family.isBlank()) {
                            return;
                        }
                        family = family.trim();
                        boolean regular = face.style_flags() == 0L;
                        Candidate previous = found.get(family);
                        if (previous == null || (regular && !previous.regular)) {
                            found.put(family, new Candidate(file, regular));
                        }
                    } finally {
                        FreeType.FT_Done_Face(face);
                    }
                }
            } finally {
                MemoryUtil.memFree(buffer);
            }
        } catch (IOException | RuntimeException exception) {
            // A broken font file is skipped.
        }
    }

    private record Candidate(Path path, boolean regular) {
    }
}
