# Create: Mint & Machine - Molten Metals

A NeoForge 1.21.1 mod for the Create: Mint & Machine modpack. It adds molten versions of the metals that
Create: Metallurgy has no fluid for, with buckets and
Metallurgy melting, bulk melting and casting recipes.

- **Each fluid only casts back into its own metal.** Nothing turns one metal into another, so every metal still needs
  its own mod's steps to make in the first place.
- **They behave like Metallurgy's molten metals:** whatever falls in slows down, catches fire and takes Metallurgy's
  molten-metal damage; dropped items burn (fire-proof ones float); boats catch fire; fires are never put out; source
  blocks pop like lava and can set flammable blocks nearby alight (with the `doFireTick` rule on).
- **Water hardens them, as it does Metallurgy's:** a source block that touches water becomes a Block of Slag, and
  flowing metal becomes cobblestone.
- **Recipes only load with their mod.** Every recipe needs Metallurgy and the item it melts or makes, so the mod works
  in any pack that has Metallurgy; metals whose mods are missing just have a fluid and a bucket.
- One grey molten texture (Metallurgy's molten steel, turned grey) is tinted per metal, in the world and in tanks.
- The buckets use Metallurgy's bucket picture, with the metal brimming over the rim and dripping down the side, in the
  same colour as the fluid.

## Recipes

Numbers follow Metallurgy 1.0.3's own iron and tungsten recipes:

| Form | Recipe | Amount |
|---|---|---|
| ingot, plate | melting | 90 mB |
| nugget | melting | 10 mB |
| raw ore, crushed ore | melting | 90 mB + 45 mB slag |
| storage block | bulk melting | 810 mB |
| raw ore block | bulk melting | 810 mB + 405 mB slag |
| casting table | ingot / nugget / plate mould | 90 / 10 / 90 mB |
| casting basin | block | 810 mB |

Heat: metals at 3000 °C or more need a superheated foundry; the rest heated. Bulk melting needs heat
`temperature / 200`, as Metallurgy works out its own (iron 1538 °C → 7, tungsten 3422 °C → 17). Game metals have a
made-up temperature that puts them in a tier. Heated metals stay below 1800 °C so their bulk melting heat stays at 8 or
less; zirconium (really 1855 °C) is listed at 1750 °C for that reason.

## Metals

| Metal | From | Heat | Melts |
|---|---|---|---|
| **Tech** | | | |
| Cast Iron | TFMG | heated | ingot, nugget, plate, block |
| Industrial Iron | Create Deco | heated | ingot, nugget, plate, block |
| Titanium | Northstar | heated | ingot, nugget, plate, block, raw |
| Martian Steel | Northstar | heated | ingot, plate, block |
| Platinum | Create Propulsion | heated | ingot, nugget, plate, block, raw, raw block, crushed |
| Shadow Steel | Create | superheated | ingot, plate |
| Refined Radiance | Create | superheated | ingot, plate |
| Chorium | Create Encased | heated | ingot, plate |
| Magnetic Alloy | TFMG | heated | ingot, plate |
| Klaxium | Let It Walk | heated | ingot, nugget, plate |
| Zirconium | Split the Atom | heated | ingot, raw, raw block |
| **Magic** | | | |
| Manasteel | Botania | heated | ingot, nugget, block |
| Elementium | Botania | heated | ingot, nugget, block |
| Terrasteel | Botania | heated | ingot, nugget, block |
| Gaia Spirit | Botania | superheated | ingot |
| Starmetal | Astral Sorcery | heated | ingot, nugget, raw, raw block, crushed, block (the Create: Mint & Machine pack's `kubejs:starmetal_block`) |
| Deorum | Forbidden Arcanus | heated | ingot, nugget, block |
| Obsidiansteel | Forbidden Arcanus | heated | ingot, block |
| Thaumium | Thaumaturge | heated | ingot, nugget, plate, block |
| Void Metal | Thaumaturge | superheated | ingot, nugget, plate, block |
| Koboldite | Just Another Witchery Remake | heated | ingot, nugget (not Koboldite Dust: hobgoblins trade nine dust and a gold ingot for one nugget, which melting would skip) |
| Starshard | Stardew Accessories | heated | ingot |
| **Essence ingots** | | | |
| Prosperity | Mystical Agriculture | heated | ingot, nugget, block |
| Inferium | Mystical Agriculture | heated | ingot, nugget, block |
| Prudentium | Mystical Agriculture | heated | ingot, nugget, block |
| Tertium | Mystical Agriculture | heated | ingot, nugget, block |
| Imperium | Mystical Agriculture | heated | ingot, nugget, block |
| Supremium | Mystical Agriculture | heated | ingot, nugget, block |
| Awakened Supremium | Mystical Agriculture | superheated | ingot, nugget, block |
| Soulium | Mystical Agriculture | heated | ingot, nugget, block |
| Crystal | Applied Botanical Machinery | heated | ingot, block |
| Malachite | Applied Botanical Machinery | heated | ingot, block |
| Saffron | Applied Botanical Machinery | superheated | ingot, block |
| Botanical Shadow | Applied Botanical Machinery | superheated | ingot, block |
| Crimson | Applied Botanical Machinery | superheated | ingot, block |
| Aureate | Applied Botanical Machinery | superheated | ingot, block |
| Mazarine | Applied Botanical Machinery | superheated | ingot, block |
| **Boss and dimension metals** | | | |
| Ancient Metal | L_Ender's Cataclysm | heated | ingot, nugget, block |
| Black Steel | L_Ender's Cataclysm | heated | ingot, nugget, block |
| Cursium | L_Ender's Cataclysm | superheated | ingot, block |
| Enderite | L_Ender's Cataclysm | superheated | ingot |
| Ignitium | L_Ender's Cataclysm | superheated | ingot, block |
| Witherite | L_Ender's Cataclysm | superheated | ingot, block |
| Ironwood | Twilight Forest | heated | ingot, block |
| Knightmetal | Twilight Forest | heated | ingot, block |
| Steeleaf | Twilight Forest | heated | ingot, block |
| Fiery Metal | Twilight Forest | superheated | ingot, block |
| Wrought Iron | Twilight Forest | heated | ingot (wrought iron bar) |
| Cloggrum | The Undergarden | heated | ingot, nugget, block, raw, raw block, crushed (Create x The Undergarden) |
| Froststeel | The Undergarden | heated | ingot, nugget, block, raw, raw block, crushed (Create x The Undergarden) |
| Rogdorium | The Undergarden | heated | ingot (rogdorium), nugget, block |
| Forgotten Metal | The Undergarden | superheated | ingot, nugget, block |
| Stratus | Deep Aether | superheated | ingot, block |
| Noctite | Create: Riftborne | superheated | ingot, nugget (not raw noctite: its ingot is made by deploying a sturdy sheet onto an unstable noctite ingot, which melting would skip) |
| Diamond | Minecraft | heated | gem (diamond), block; for casting tool and armor parts |
| Tumbaga | Create: Totem Factory | heated | ingot (alloy), nugget, sheet, block |

Only forms whose crafting ratio is exactly 9 nuggets = 1 ingot = 1 plate, and 1 block = 9 ingots, melt, so melting
and casting can't duplicate anything. That's why a few are left out (Cataclysm's Block of Enderite has no ingot recipe;
TFMG's laminated magnetic alloy block isn't a storage block). Thorium is left out because Create Nuclear already has a thorium fluid.

## Changing the list

`src/main/resources/molten_metals.json` is the one list. After editing it, run `python3 tools/generate.py` to rewrite
the lang file, models, recipes and the Metallurgy tag; `./gradlew build` runs tests that check they match.
`tools/make_texture.py` rebuilds the grey fluid and bucket textures from a Metallurgy jar.

## Licence

MIT. The fluid and bucket textures are made from Create: Metallurgy's molten steel textures (MIT, LucReeper74).

`tools/pack/scan_pack.py` scans a modpack instance (mod jars and `kubejs/`) for these metals' items, tags and recipes,
and `tools/pack/check_ratios.py` then flags any recipe in the pack that turns a metal's forms into more of that metal
than went in (by the melting values above).
