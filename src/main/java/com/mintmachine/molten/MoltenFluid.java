package com.mintmachine.molten;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.core.particles.ParticleTypes;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * Source blocks pop and crackle like lava and, like Create: Metallurgy's molten fluids (its MoltenFluidSource),
 * set flammable blocks nearby alight when the doFireTick rule is on. Flowing blocks are ordinary.
 */
public final class MoltenFluid {
    private MoltenFluid() {
    }

    public static class Source extends BaseFlowingFluid.Source {
        public Source(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
            super.animateTick(level, pos, state, random);
            BlockPos above = pos.above();
            BlockState aboveState = level.getBlockState(above);
            if (!aboveState.isAir() || aboveState.isSolidRender(level, above)) {
                return;
            }
            if (random.nextInt(100) == 0) {
                double x = pos.getX() + random.nextDouble();
                double y = pos.getY() + 1.0;
                double z = pos.getZ() + random.nextDouble();
                level.addParticle(ParticleTypes.LAVA, x, y, z, 0.0, 0.0, 0.0);
                level.playLocalSound(x, y, z, SoundEvents.LAVA_POP, SoundSource.BLOCKS,
                        0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.15F, false);
            }
            if (random.nextInt(200) == 0) {
                level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS,
                        0.2F + random.nextFloat() * 0.2F, 0.9F + random.nextFloat() * 0.15F, false);
            }
        }

        @Override
        @SuppressWarnings("deprecation") // blocksMotion: the same check vanilla lava makes
        protected void randomTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
            if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) {
                return;
            }
            int tries = random.nextInt(3);
            if (tries > 0) {
                BlockPos p = pos;
                for (int i = 0; i < tries; i++) {
                    p = p.offset(random.nextInt(3) - 1, 1, random.nextInt(3) - 1);
                    if (!level.isLoaded(p)) {
                        return;
                    }
                    BlockState s = level.getBlockState(p);
                    if (s.isAir()) {
                        if (hasFlammableNeighbours(level, p)) {
                            level.setBlockAndUpdate(
                                    p,
                                    EventHooks.fireFluidPlaceBlockEvent(
                                            level, p, pos, Blocks.FIRE.defaultBlockState()));
                            return;
                        }
                    } else if (s.blocksMotion()) {
                        return;
                    }
                }
            } else {
                for (int i = 0; i < 3; i++) {
                    BlockPos p = pos.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
                    if (!level.isLoaded(p)) {
                        return;
                    }
                    if (level.isEmptyBlock(p.above()) && isFlammable(level, p, Direction.UP)) {
                        level.setBlockAndUpdate(
                                p.above(),
                                EventHooks.fireFluidPlaceBlockEvent(
                                        level, p.above(), pos, Blocks.FIRE.defaultBlockState()));
                    }
                }
            }
        }

        @Override
        protected boolean isRandomlyTicking() {
            return true;
        }

        private static boolean hasFlammableNeighbours(LevelReader level, BlockPos pos) {
            for (Direction d : Direction.values()) {
                if (isFlammable(level, pos.relative(d), d.getOpposite())) {
                    return true;
                }
            }
            return false;
        }

        @SuppressWarnings("deprecation") // hasChunkAt: the same check vanilla lava makes
        private static boolean isFlammable(LevelReader level, BlockPos pos, Direction face) {
            if (pos.getY() >= level.getMinBuildHeight()
                    && pos.getY() < level.getMaxBuildHeight()
                    && !level.hasChunkAt(pos)) {
                return false;
            }
            return level.getBlockState(pos).isFlammable(level, pos, face);
        }
    }

    public static class Flowing extends BaseFlowingFluid.Flowing {
        public Flowing(Properties properties) {
            super(properties);
        }
    }
}
