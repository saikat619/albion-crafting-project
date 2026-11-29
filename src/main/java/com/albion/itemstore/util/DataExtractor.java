package com.albion.itemstore.util;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.experimental.UtilityClass;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@UtilityClass
public class DataExtractor {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private static final Pattern TIER_PATTERN = Pattern.compile("^T(\\d)_");
    private static final Pattern ENCHANT_PATTERN = Pattern.compile("@(\\d)$");

    public String extractDisplayName(JsonNode node, String fallback) {
        JsonNode localized = node.get("LocalizedNames");
        if (localized != null && localized.has("EN-US")) {
            return localized.get("EN-US").asText();
        }
        String name = extractTextOrNull(node, "Name");
        return name != null ? name : fallback;
    }

    public Integer extractTier(String uniqueName) {
        Matcher m = TIER_PATTERN.matcher(uniqueName);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return null;
    }

    public String extractTextOrNull(JsonNode node, String field) {
        JsonNode child = node.get(field);
        return (child == null || child.isNull()) ? null : child.asText();
    }

    public Integer extractEnchantment(String uniqueName) {
        Matcher m = ENCHANT_PATTERN.matcher(uniqueName);
        if (m.find()) {
            return Integer.parseInt(m.group(1));
        }
        return 0;
    }

    public LocalDateTime parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
