package dev.lightoftheworld.item;

import dev.lightoftheworld.faith.Prayers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * The Holy Bible. Right click: read it. Sneak + right click (or the Pray key, V): pray.
 */
public class BibleItem extends Item {

    /** Set by the client: opens the Bible screen. */
    public static Runnable openScreen = () -> { };

    public BibleItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (user.isSneaking()) {
            // praying is handled by the pray key on the client (it knows whether to open the prayer menu)
            if (world.isClient()) BibleItem.prayFromClient.run();
            return ActionResult.SUCCESS;
        }
        if (world.isClient()) {
            openScreen.run();
        } else {
            world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1.0f, 0.9f);
        }
        return ActionResult.SUCCESS;
    }

    /** Set by the client: the same as pressing the Pray key. */
    public static Runnable prayFromClient = () -> { };

    @Override
    public void onCraftByPlayer(ItemStack stack, PlayerEntity player) {
        super.onCraftByPlayer(stack, player);
        if (player instanceof ServerPlayerEntity sp && !Prayers.canPray(sp)) {
            sp.sendMessage(Text.literal("To learn to pray: find a church, read this Bible inside it, then pray before you sleep.")
                    .formatted(Formatting.GOLD), false);
        }
    }
}
