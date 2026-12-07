package com.mintmachine.molten;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Reads the metal list ({@code /molten_metals.json} in the jar). Plain Java, so the tests can use it too. */
public final class MetalList {
    public static final String RESOURCE = "/molten_metals.json";
    private static final Pattern ID = Pattern.compile("[a-z][a-z0-9_]*");
    private static final Pattern COLOUR = Pattern.compile("#[0-9a-fA-F]{6}");

    private MetalList() {
    }

    public static List<Metal> load() {
        try (InputStream in = MetalList.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(RESOURCE + " is missing from the mod jar");
            }
            return parse(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static List<Metal> parse(Reader reader) {
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
        List<Metal> metals = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (JsonElement e : root.getAsJsonArray("metals")) {
            JsonObject o = e.getAsJsonObject();
            String id = o.get("id").getAsString();
            if (!ID.matcher(id).matches()) {
                throw new IllegalArgumentException("Bad metal id: " + id);
            }
            if (!seen.add(id)) {
                throw new IllegalArgumentException("Metal listed twice: " + id);
            }
            String tint = o.get("tint").getAsString();
            if (!COLOUR.matcher(tint).matches()) {
                throw new IllegalArgumentException("Bad tint for " + id + ": " + tint);
            }
            String heat = o.get("heat").getAsString();
            if (!heat.equals("heated") && !heat.equals("superheated")) {
                throw new IllegalArgumentException("Bad heat for " + id + ": " + heat);
            }
            int light = o.get("light").getAsInt();
            if (light < 0 || light > 15) {
                throw new IllegalArgumentException("Bad light level for " + id + ": " + light);
            }
            metals.add(new Metal(id, o.get("name").getAsString(), o.get("temperature").getAsInt(),
                    heat.equals("superheated"), light, Integer.parseInt(tint.substring(1), 16)));
        }
        return List.copyOf(metals);
    }
}
