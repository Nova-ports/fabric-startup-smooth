package io.github.halva212.startupsmooth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class ZipResourceIndex {
    private final ZipFile archive;
    private final Map<String, List<ZipEntry>> buckets;

    public ZipResourceIndex(ZipFile archive, String packRoot) {
        this.archive = archive;
        this.buckets = new HashMap<>();
        var entries = archive.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String name = entry.getName();
            if (entry.isDirectory() || !name.startsWith(packRoot)) {
                continue;
            }
            int typeEnd = name.indexOf('/', packRoot.length());
            int namespaceEnd = typeEnd < 0 ? -1 : name.indexOf('/', typeEnd + 1);
            int folderEnd = namespaceEnd < 0 ? -1 : name.indexOf('/', namespaceEnd + 1);
            if (folderEnd >= 0) {
                String key = name.substring(0, folderEnd + 1);
                buckets.computeIfAbsent(key, unused -> new ArrayList<>()).add(entry);
            }
        }
    }

    public boolean matches(ZipFile candidate) {
        return archive == candidate;
    }

    public Enumeration<? extends ZipEntry> entries(String folder) {
        return Collections.enumeration(buckets.getOrDefault(folder, List.of()));
    }
}
