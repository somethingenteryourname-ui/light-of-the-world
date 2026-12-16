package dev.lightoftheworld.cross;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * A cross. Right click: Ward. R / G / H: Smite, Sanctuary, Judgment (if this cross is strong enough).
 * Hits on the mobs it works on burn them with holy light.
 */
public class CrossItem extends Item {

    public final CrossTier tier;

    public CrossItem(Settings settings, CrossTier tier) {
        super(settings);
        this.tier = tier;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (user instanceof ServerPlayerEntity sp) {
            CrossPowers.useWith(sp, 0, tier, hand);
            return ActionResult.SUCCESS_SERVER;
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.postHit(stack, target, attacker);
        if (attacker instanceof ServerPlayerEntity p) CrossPowers.onMeleeHit(p, this, target);
    }
}
