package net.migueel26.faunaandorchestra.util;

import net.migueel26.faunaandorchestra.item.ModItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class CrowUtil {
    public static boolean isCotton(ItemStack stack) {
        return stack.is(ModItems.COTTON.get());
    }

    public static boolean carriesCotton(Player player) {
        return player.getInventory().contains(CrowUtil::isCotton);
    }

    public static void dropCotton(Player player) {
        ItemStack dropped = ItemStack.EMPTY;
        if (isCotton(player.getMainHandItem())) {
            dropped = player.getItemInHand(InteractionHand.MAIN_HAND).split(1);
        } else if (isCotton(player.getOffhandItem())) {
            dropped = player.getItemInHand(InteractionHand.OFF_HAND).split(1);
        } else {
            Inventory inventory = player.getInventory();
            List<Integer> slots = new ArrayList<>();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                if (isCotton(inventory.getItem(i))) slots.add(i);
            }
            if (!slots.isEmpty()) {
                dropped = inventory.removeItem(slots.get(player.getRandom().nextInt(slots.size())), 1);
            }
        }
        if (dropped.isEmpty()) return;

        Level level = player.level();
        ItemEntity item = new ItemEntity(level, player.getX(), player.getEyeY() - 0.3, player.getZ(), dropped);
        float angle = player.getRandom().nextFloat() * ((float) Math.PI * 2.0F);
        item.setDeltaMovement(Math.cos(angle) * 0.25, 0.25, Math.sin(angle) * 0.25);
        item.setPickUpDelay(40);
        level.addFreshEntity(item);
    }

}
