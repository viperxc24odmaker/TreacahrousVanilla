package com.pixelforge.sniffershollow.item;

import com.pixelforge.sniffershollow.SniffersHollow;
import com.pixelforge.sniffershollow.entity.HollowSnifferEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class SniffersCallItem extends Item {
    public SniffersCallItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world instanceof ServerWorld sw) {
            Vec3d look = user.getRotationVec(1.0f);
            BlockPos pos = BlockPos.ofFloored(
                    user.getX() + look.x * 2.5,
                    user.getY(),
                    user.getZ() + look.z * 2.5);
            HollowSnifferEntity entity = new HollowSnifferEntity(SniffersHollow.HOLLOW_SNIFFER, sw);
            entity.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0f, 0.0f);
            sw.spawnEntity(entity);
            sw.spawnParticles(ParticleTypes.END_ROD,
                    pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 25, 0.4, 0.5, 0.4, 0.05);
            sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.NEUTRAL, 0.8f, 0.8f);
            ItemStack stack = user.getStackInHand(hand);
            if (!user.isCreative()) stack.decrement(1);
        }
        return ActionResult.SUCCESS;
    }
}
