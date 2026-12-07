package com.mintmachine.molten;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * Behaves like Create: Metallurgy's molten fluids (its MoltenFluidType): slows whatever is in it, sets it on fire
 * and hurts it with Metallurgy's molten-metal damage, burns dropped items, sets boats alight, and never puts fires out.
 * Colour and textures are set on the client in {@link com.mintmachine.molten.client.MoltenClient}.
 */
public class MoltenFluidType extends FluidType {
    /** Metallurgy's damage type, so deaths read the same as in its own fluids. */
    static final ResourceKey<DamageType> METALLURGY_MOLTEN = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("createmetallurgy", "molten_fluid"));
    private static final int FIRE_TICKS = 15;
    private static final float DAMAGE = 4.0F;

    private final Metal metal;

    public MoltenFluidType(Metal metal) {
        super(Properties.create()
                .descriptionId("fluid_type." + MoltenMetals.MOD_ID + "." + metal.fluidName())
                .temperature(metal.temperature())
                .viscosity(2000)
                .density(1400)
                .lightLevel(metal.light())
                .canSwim(false)
                .canDrown(false)
                .canHydrate(false)
                .canExtinguish(false)
                .canConvertToSource(false)
                .supportsBoating(false)
                .pathType(PathType.LAVA)
                .adjacentPathType(null)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA));
        this.metal = metal;
    }

    public Metal metal() {
        return metal;
    }

    static DamageSource damage(Level level) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(METALLURGY_MOLTEN)
                .map(DamageSource::new)
                .orElseGet(() -> level.damageSources().lava());
    }

    @Override
    public boolean move(FluidState state, LivingEntity entity, Vec3 movementVector, double gravity) {
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.3, 0.8, 0.3));
        if (!entity.fireImmune()) {
            entity.setRemainingFireTicks(FIRE_TICKS);
            if (entity.hurt(damage(entity.level()), DAMAGE)) {
                entity.playSound(SoundEvents.GENERIC_BURN, 0.4F, 3.0F);
            }
        }
        // false: the normal fluid movement still runs, as in Metallurgy
        return false;
    }

    @Override
    public void setItemMovement(ItemEntity entity) {
        if (entity.fireImmune()) {
            Vec3 v = entity.getDeltaMovement();
            entity.setDeltaMovement(v.x * 0.95, v.y + (v.y < 0.06 ? 5.0E-4 : 0.0), v.z * 0.95);
            return;
        }
        entity.setRemainingFireTicks(FIRE_TICKS);
        if (entity.hurt(damage(entity.level()), DAMAGE)) {
            entity.playSound(SoundEvents.GENERIC_BURN, 0.4F, 3.0F);
        }
    }

    @Override
    public boolean supportsBoating(Boat boat) {
        boat.setRemainingFireTicks(FIRE_TICKS);
        return super.supportsBoating(boat);
    }

    @Override
    public boolean canExtinguish(Entity entity) {
        return false;
    }
}
