package com.mintmachine.molten.client;

import com.mintmachine.molten.Metal;
import com.mintmachine.molten.MoltenMetals;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;
import com.mojang.blaze3d.shaders.FogShape;
import org.joml.Vector3f;

/** One grey molten texture for every metal, tinted per metal; buckets take the same tint. */
public final class MoltenClient {
    static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath(MoltenMetals.MOD_ID, "block/molten_still");
    static final ResourceLocation FLOW = ResourceLocation.fromNamespaceAndPath(MoltenMetals.MOD_ID, "block/molten_flow");

    private MoltenClient() {
    }

    /** Called from the mod constructor on the client only. */
    public static void init(IEventBus modBus) {
        modBus.addListener(MoltenClient::registerExtensions);
        modBus.addListener(MoltenClient::registerItemColours);
    }

    private static void registerExtensions(RegisterClientExtensionsEvent event) {
        for (MoltenMetals.Entry e : MoltenMetals.entries()) {
            event.registerFluidType(new Extensions(e.metal()), e.type().get());
        }
    }

    private static void registerItemColours(RegisterColorHandlersEvent.Item event) {
        // Tints the fluid layer of the neoforge:fluid_container bucket models with the fluid's colour
        Item[] buckets = MoltenMetals.entries().stream().map(e -> e.bucket().get()).toArray(Item[]::new);
        event.register(new DynamicFluidContainerModel.Colors(), buckets);
    }

    private record Extensions(Metal metal) implements IClientFluidTypeExtensions {
        @Override
        public ResourceLocation getStillTexture() {
            return STILL;
        }

        @Override
        public ResourceLocation getFlowingTexture() {
            return FLOW;
        }

        @Override
        public int getTintColor() {
            return metal.argb();
        }

        @Override
        public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                       float darkenWorldAmount, Vector3f fluidFogColor) {
            int c = metal.tint();
            return new Vector3f(((c >> 16) & 0xFF) / 255F, ((c >> 8) & 0xFF) / 255F, (c & 0xFF) / 255F);
        }

        @Override
        public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick,
                                    float nearDistance, float farDistance, FogShape shape) {
            // As thick as lava's
            RenderSystem.setShaderFogStart(0.25F);
            RenderSystem.setShaderFogEnd(1.0F);
        }
    }
}
