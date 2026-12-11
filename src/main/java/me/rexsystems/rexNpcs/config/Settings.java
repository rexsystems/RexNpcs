package me.rexsystems.rexNpcs.config;

import java.util.List;
import java.util.Map;

public record Settings(
        double lookRange,
        int lookIntervalTicks,
        boolean resetRotation,
        double hologramOffset,
        double hologramSpacing,
        boolean hologramBackground,
        boolean hologramShadow,
        long clickDebounceMillis,
        boolean proxyEnabled,
        Map<String, String> messages,
        List<String> help,
        List<String> info) {

    public String message(String key) {
        return messages.getOrDefault(key, "");
    }

    public String prefixed(String key) {
        return message(key).replace("<prefix>", message("prefix"));
    }

    public List<String> helpLines() {
        return prefixAll(help);
    }

    public List<String> infoLines() {
        return prefixAll(info);
    }

    private List<String> prefixAll(List<String> lines) {
        return lines.stream().map(line -> line.replace("<prefix>", message("prefix"))).toList();
    }
}
