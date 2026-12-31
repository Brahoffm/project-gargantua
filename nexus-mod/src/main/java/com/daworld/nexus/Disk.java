package com.daworld.nexus;

import net.minecraft.Util;
import net.minecraft.nbt.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.*;

/** Writes and reads the files of the Nexus. Writing is done on a thread of its own, one file after the other, and the file before is kept. */
public final class Disk {
    private static final ExecutorService PEN = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "Nexus saving"); t.setDaemon(true); return t; });
    /** waits until everything is written; only when the server stops */
    public static void finish() { try { PEN.submit(() -> { }).get(120, TimeUnit.SECONDS); } catch (Exception e) { Nexus.LOG.error("The Nexus could not finish saving", e); } }
    public static void write(Path file, CompoundTag t) {
        PEN.execute(() -> {
            try { Files.createDirectories(file.getParent()); Path fresh = file.resolveSibling(file.getFileName() + ".new"); NbtIo.writeCompressed(t, fresh); Util.safeReplaceFile(file, fresh, file.resolveSibling(file.getFileName() + ".old")); }
            catch (IOException e) { Nexus.LOG.error("The Nexus could not save {}", file, e); }
        });
    }
    /** the file, or the one before it when it can't be read */
    public static CompoundTag read(Path file) {
        for (Path p : new Path[]{file, file.resolveSibling(file.getFileName() + ".old")}) if (Files.exists(p)) try { return NbtIo.readCompressed(p, NbtAccounter.unlimitedHeap()); } catch (IOException e) { Nexus.LOG.error("The Nexus could not read {}", p, e); }
        return null;
    }
}
