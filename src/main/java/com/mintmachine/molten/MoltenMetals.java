package com.mintmachine.molten;

import com.mintmachine.molten.client.MoltenClient;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers a molten fluid, its block and its bucket for every metal in {@code molten_metals.json}.
 * The Metallurgy melting and casting recipes are plain data files in this jar.
 */
@Mod(MoltenMetals.MOD_ID)
public final class MoltenMetals {
    public static final String MOD_ID = "mintmachine_molten";
    public static final List<Metal> METALS = MetalList.load();

    private static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

    /** Everything registered for one metal. */
    public record Entry(Metal metal,
                        DeferredHolder<FluidType, MoltenFluidType> type,
                        DeferredHolder<Fluid, MoltenFluid.Source> source,
                        DeferredHolder<Fluid, MoltenFluid.Flowing> flowing,
                        DeferredBlock<LiquidBlock> block,
                        DeferredItem<BucketItem> bucket) {
    }

    static {
        for (Metal metal : METALS) {
            ENTRIES.put(metal.id(), register(metal));
        }
        TABS.register("molten_metals", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup." + MOD_ID))
                .icon(() -> new ItemStack(ENTRIES.values().iterator().next().bucket().get()))
                .displayItems((params, output) -> ENTRIES.values().forEach(e -> output.accept(e.bucket().get())))
                .build());
    }

    public MoltenMetals(IEventBus modBus) {
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(MoltenMetals::commonSetup);
        if (FMLEnvironment.dist.isClient()) {
            MoltenClient.init(modBus);
        }
    }

    public static Collection<Entry> entries() {
        return Collections.unmodifiableCollection(ENTRIES.values());
    }

    private static Entry register(Metal metal) {
        // The fluids, block and bucket all need the same Properties, which in turn point back at them
        BaseFlowingFluid.Properties[] props = new BaseFlowingFluid.Properties[1];
        var type = FLUID_TYPES.register(metal.fluidName(), () -> new MoltenFluidType(metal));
        var source = FLUIDS.register(metal.fluidName(), () -> new MoltenFluid.Source(props[0]));
        var flowing = FLUIDS.register(metal.flowingName(), () -> new MoltenFluid.Flowing(props[0]));
        var block = BLOCKS.register(
                metal.fluidName(),
                () -> new LiquidBlock(
                        source.get(),
                        BlockBehaviour.Properties.of()
                                .mapColor(MapColor.FIRE)
                                .replaceable()
                                .noCollission()
                                .randomTicks()
                                .strength(100.0F)
                                .lightLevel(state -> metal.light())
                                .pushReaction(PushReaction.DESTROY)
                                .noLootTable()
                                .liquid()
                                .sound(SoundType.EMPTY)));
        // Exactly BucketItem, so NeoForge gives it the usual bucket fluid handler
        var bucket = ITEMS.register(metal.bucketName(), () -> new BucketItem(source.get(),
                new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
        props[0] = new BaseFlowingFluid.Properties(type, source, flowing)
                .block(block)
                .bucket(bucket)
                .levelDecreasePerBlock(2)
                .tickRate(25)
                .slopeFindDistance(3)
                .explosionResistance(100.0F);
        return new Entry(metal, type, source, flowing, block, bucket);
    }

    /** Metallurgy's Block of Slag, looked up by name so this mod has no compile-time link to Metallurgy. */
    static final ResourceLocation SLAG_BLOCK = ResourceLocation.fromNamespaceAndPath("createmetallurgy", "slag_block");

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ENTRIES.values().forEach(e -> DispenserBlock.registerBehavior(e.bucket().get(), BUCKET_DISPENSE));
            registerWaterInteractions();
        });
    }

    /**
     * Molten metal touching water hardens the way Metallurgy's own molten metals do:
     * a source block becomes a Block of Slag and flowing metal becomes cobblestone.
     * Only sources give slag, so a flowing stream next to water can't be farmed for it.
     */
    private static void registerWaterInteractions() {
        BlockState slag = BuiltInRegistries.BLOCK.getOptional(SLAG_BLOCK)
                .map(Block::defaultBlockState)
                .orElse(Blocks.OBSIDIAN.defaultBlockState());
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        FluidType water = Fluids.WATER.getFluidType();
        for (Entry e : ENTRIES.values()) {
            FluidInteractionRegistry.addInteraction(
                    e.type().get(),
                    new FluidInteractionRegistry.InteractionInformation(
                            water, fluid -> fluid.isSource() ? slag : cobble));
        }
    }

    /** Dispensers pour these buckets out, as they do lava buckets. */
    private static final DispenseItemBehavior BUCKET_DISPENSE = new DefaultDispenseItemBehavior() {
        private final DefaultDispenseItemBehavior fallback = new DefaultDispenseItemBehavior();

        @Override
        public ItemStack execute(BlockSource source, ItemStack stack) {
            BucketItem bucket = (BucketItem) stack.getItem();
            BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
            Level level = source.level();
            if (bucket.emptyContents(null, level, pos, null, stack)) {
                bucket.checkExtraContent(null, level, stack, pos);
                return this.consumeWithRemainder(source, stack, new ItemStack(Items.BUCKET));
            }
            return fallback.dispense(source, stack);
        }
    };
}
