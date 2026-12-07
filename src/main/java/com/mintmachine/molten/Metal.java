package com.mintmachine.molten;

/**
 * One molten metal from {@code molten_metals.json}: what the fluid is called and how it behaves.
 * The recipes for it are data files written by tools/generate.py from the same list.
 *
 * @param id          registry path without the "molten_" prefix, e.g. "manasteel"
 * @param name        English name, e.g. "Molten Manasteel"
 * @param temperature melting point in degrees C (a tier for game metals); also the fluid type's temperature
 * @param superheated whether the foundry needs a superheated burner to melt it
 * @param light       light level of the fluid block
 * @param tint        RGB colour laid over the shared grey molten texture
 */
public record Metal(String id, String name, int temperature, boolean superheated, int light, int tint) {

    /** Registry path of the source fluid, fluid type, block and the prefix of the bucket. */
    public String fluidName() {
        return "molten_" + id;
    }

    public String flowingName() {
        return "flowing_molten_" + id;
    }

    public String bucketName() {
        return fluidName() + "_bucket";
    }

    /** ARGB with full alpha, as fluid rendering and item colours want it. */
    public int argb() {
        return 0xFF000000 | tint;
    }
}
