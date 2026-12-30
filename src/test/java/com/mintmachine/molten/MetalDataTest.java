package com.mintmachine.molten;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the metal list and the files tools/generate.py writes from it. */
class MetalDataTest {
    private static final Path RES = Path.of("src/main/resources");
    private static final String MOD = "mintmachine_molten";
    private static final Map<String, Integer> MELT_AMOUNT = Map.of(
            "ingot", 90, "nugget", 10, "plate", 90, "raw", 90, "crushed", 90, "block", 810, "raw_block", 810);
    private static final Map<String, Integer> CAST_AMOUNT =
            Map.of("ingot", 90, "nugget", 10, "plate", 90, "block", 810);

    private static List<Metal> metals;
    private static JsonArray raw;

    @BeforeAll
    static void load() throws IOException {
        try (Reader r = Files.newBufferedReader(RES.resolve("molten_metals.json"))) {
            metals = MetalList.parse(r);
        }
        try (Reader r = Files.newBufferedReader(RES.resolve("molten_metals.json"))) {
            raw = JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("metals");
        }
    }

    private static JsonObject json(Path p) throws IOException {
        try (Reader r = Files.newBufferedReader(p)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    @Test
    void listParsesWithSensibleNumbers() {
        assertEquals(56, metals.size());
        for (Metal m : metals) {
            assertTrue(m.name().startsWith("Molten "), m.id());
            // Metallurgy melts below about 3000 C heated and above it superheated; keep bulk heat reachable
            if (m.superheated()) {
                assertTrue(m.temperature() >= 3000 && m.temperature() <= 3599, m.id());
            } else {
                assertTrue(m.temperature() >= 200 && m.temperature() < 1800, m.id());
            }
        }
    }

    @Test
    void everyItemBelongsToOneMetalAndCastsOnlyIntoItsOwnForms() {
        Map<String, String> owner = new HashMap<>();
        for (JsonElement e : raw) {
            JsonObject m = e.getAsJsonObject();
            String id = m.get("id").getAsString();
            JsonObject melt = m.getAsJsonObject("melt");
            assertTrue(melt.has("ingot"), id + " has no ingot");
            for (String form : melt.keySet()) {
                assertTrue(MELT_AMOUNT.containsKey(form), id + ": unknown form " + form);
                for (JsonElement item : melt.getAsJsonArray(form)) {
                    String prev = owner.put(item.getAsString(), id);
                    assertEquals(null, prev, item.getAsString() + " is in two metals");
                }
            }
            JsonObject cast = m.getAsJsonObject("cast");
            assertTrue(cast.has("ingot"), id + " casts no ingot");
            for (String form : cast.keySet()) {
                assertTrue(CAST_AMOUNT.containsKey(form), id + ": unknown cast form " + form);
                String item = cast.get(form).getAsString();
                boolean melts = melt.has(form) && stream(melt.getAsJsonArray(form)).anyMatch(item::equals);
                assertTrue(melts, id + " casts " + item + " but does not melt it at the same amount");
            }
        }
    }

    @Test
    void clientFilesAndNamesExist() throws IOException {
        JsonObject lang = json(RES.resolve("assets/" + MOD + "/lang/en_us.json"));
        for (Metal m : metals) {
            assertEquals(m.name(), lang.get("fluid_type." + MOD + "." + m.fluidName()).getAsString());
            assertEquals(m.name(), lang.get("block." + MOD + "." + m.fluidName()).getAsString());
            assertEquals(m.name() + " Bucket", lang.get("item." + MOD + "." + m.bucketName()).getAsString());
            assertTrue(Files.exists(RES.resolve("assets/" + MOD + "/blockstates/" + m.fluidName() + ".json")), m.id());
            JsonObject bucket = json(RES.resolve("assets/" + MOD + "/models/item/" + m.bucketName() + ".json"));
            assertEquals("minecraft:item/generated", bucket.get("parent").getAsString());
            JsonObject layers = bucket.getAsJsonObject("textures");
            assertEquals(MOD + ":item/molten_bucket", layers.get("layer0").getAsString());
            assertEquals(MOD + ":item/molten_bucket_fluid", layers.get("layer1").getAsString());
        }
        assertNotNull(lang.get("itemGroup." + MOD));
        for (String t : List.of("molten_still", "molten_flow")) {
            assertTrue(Files.exists(RES.resolve("assets/" + MOD + "/textures/block/" + t + ".png")), t);
            assertTrue(Files.exists(RES.resolve("assets/" + MOD + "/textures/block/" + t + ".png.mcmeta")), t);
        }
        // The bucket and the metal fit together: same size, and no pixel drawn by both
        BufferedImage bucket = ImageIO.read(RES.resolve("assets/" + MOD + "/textures/item/molten_bucket.png").toFile());
        BufferedImage metal = ImageIO.read(RES.resolve("assets/" + MOD + "/textures/item/molten_bucket_fluid.png")
                .toFile());
        assertEquals(16, bucket.getWidth());
        assertEquals(16, bucket.getHeight());
        assertEquals(bucket.getWidth(), metal.getWidth());
        assertEquals(bucket.getHeight(), metal.getHeight());
        int metalPixels = 0;
        for (int y = 0; y < bucket.getHeight(); y++) {
            for (int x = 0; x < bucket.getWidth(); x++) {
                boolean b = (bucket.getRGB(x, y) >>> 24) != 0;
                boolean f = (metal.getRGB(x, y) >>> 24) != 0;
                assertFalse(b && f, "pixel " + x + "," + y + " is in both bucket textures");
                if (f) {
                    metalPixels++;
                }
            }
        }
        assertTrue(metalPixels > 0, "molten_bucket_fluid.png is empty");
    }

    @Test
    void recipesMatchTheList() throws IOException {
        Path recipes = RES.resolve("data/" + MOD + "/recipe");
        Set<Path> expected = new HashSet<>();
        for (JsonElement e : raw) {
            JsonObject m = e.getAsJsonObject();
            String id = m.get("id").getAsString();
            Metal metal = metals.stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
            String fluid = MOD + ":" + metal.fluidName();
            JsonObject melt = m.getAsJsonObject("melt");
            for (String form : melt.keySet()) {
                JsonArray items = melt.getAsJsonArray(form);
                boolean bulk = form.equals("block") || form.equals("raw_block");
                for (JsonElement item : items) {
                    String name = items.size() == 1 ? form : form + "_" + item.getAsString().split(":")[0];
                    Path p = recipes.resolve((bulk ? "bulk_melting" : "melting") + "/" + id + "/" + name + ".json");
                    expected.add(p);
                    JsonObject r = json(p);
                    assertEquals(
                            item.getAsString(),
                            r.getAsJsonArray("ingredients")
                                    .get(0)
                                    .getAsJsonObject()
                                    .get("item")
                                    .getAsString());
                    JsonObject out = r.getAsJsonArray("results").get(0).getAsJsonObject();
                    assertEquals(fluid, out.get("id").getAsString(), p.toString());
                    assertEquals((int) MELT_AMOUNT.get(form), out.get("amount").getAsInt(), p.toString());
                    boolean ore = form.startsWith("raw") || form.equals("crushed");
                    assertEquals(ore ? 2 : 1, r.getAsJsonArray("results").size(), p.toString());
                    if (bulk) {
                        assertEquals(metal.temperature() / 200, r.get("minHeatRequirement").getAsInt(), p.toString());
                    } else {
                        assertEquals(
                                metal.superheated() ? "superheated" : "heated",
                                r.get("heat_requirement").getAsString(),
                                p.toString());
                    }
                    assertConditions(r, item.getAsString());
                }
            }
            JsonObject cast = m.getAsJsonObject("cast");
            for (String form : cast.keySet()) {
                Path p = recipes.resolve((form.equals("block") ? "casting_in_basin" : "casting_in_table") + "/" + id
                        + "/" + form + ".json");
                expected.add(p);
                JsonObject r = json(p);
                JsonObject in = r.getAsJsonArray("ingredients").get(0).getAsJsonObject();
                assertEquals(fluid, in.get("fluid").getAsString(), p.toString());
                assertEquals((int) CAST_AMOUNT.get(form), in.get("amount").getAsInt(), p.toString());
                assertEquals(
                        cast.get(form).getAsString(),
                        r.getAsJsonObject("result")
                                .getAsJsonObject("item")
                                .get("id")
                                .getAsString());
                assertConditions(r, cast.get(form).getAsString());
            }
        }
        Set<Path> actual;
        try (Stream<Path> s = Files.walk(recipes)) {
            actual = s.filter(Files::isRegularFile).collect(Collectors.toSet());
        }
        assertEquals(expected, actual, "recipe files out of step with molten_metals.json; run tools/generate.py");
    }

    @Test
    void metallurgyTagHasEveryFluid() throws IOException {
        JsonObject tag = json(RES.resolve("data/createmetallurgy/tags/fluid/molten_material.json"));
        assertFalse(tag.get("replace").getAsBoolean());
        Set<String> ids = stream(tag.getAsJsonArray("values")).collect(Collectors.toSet());
        for (Metal m : metals) {
            assertTrue(ids.contains(MOD + ":" + m.fluidName()), m.id());
            assertTrue(ids.contains(MOD + ":" + m.flowingName()), m.id());
        }
        assertEquals(metals.size() * 2, ids.size());
    }

    private static void assertConditions(JsonObject recipe, String item) {
        JsonArray c = recipe.getAsJsonArray("neoforge:conditions");
        assertEquals("createmetallurgy", c.get(0).getAsJsonObject().get("modid").getAsString());
        assertEquals(item, c.get(1).getAsJsonObject().get("item").getAsString());
    }

    private static Stream<String> stream(JsonArray a) {
        return a.asList().stream()
                .map(e -> e.isJsonObject() ? e.getAsJsonObject().get("id").getAsString() : e.getAsString());
    }
}
