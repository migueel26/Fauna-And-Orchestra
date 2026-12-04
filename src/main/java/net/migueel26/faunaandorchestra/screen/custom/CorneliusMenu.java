package net.migueel26.faunaandorchestra.screen.custom;

import net.migueel26.faunaandorchestra.entity.custom.village_trotters.Cornelius;
import net.migueel26.faunaandorchestra.item.ModItems;
import net.migueel26.faunaandorchestra.mixins.client.accessors.ClientLevelAccessor;
import net.migueel26.faunaandorchestra.screen.ModMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class CorneliusMenu extends AbstractContainerMenu {
    public final Cornelius cornelius;
    // Visual only: sheet music being played + empty clothing slot
    private final SimpleContainer displayContainer = new SimpleContainer(2);

    public static CorneliusMenu create(int id, Inventory inventory, FriendlyByteBuf buf) {
        UUID uuid = buf.readUUID();
        Cornelius cornelius = (Cornelius) ((ClientLevelAccessor) inventory.player.level()).callGetEntities().get(uuid);
        return new CorneliusMenu(id, inventory, cornelius);
    }

    public CorneliusMenu(int id, Inventory inventory, Cornelius cornelius) {
        super(ModMenuTypes.CORNELIUS_MENU.get(), id);
        this.cornelius = cornelius;

        displayContainer.setItem(0, new ItemStack(ModItems.BACH_AIR_SHEET_MUSIC.get()));

        addPlayerInventory(inventory);
        addPlayerHotbar(inventory);

        this.addSlot(new DisplaySlot(displayContainer, 0, 107, 30));
        this.addSlot(new DisplaySlot(displayContainer, 1, 125, 30));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        // Nothing can be moved into or out of the display slots
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !(slot instanceof DisplaySlot) && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return cornelius != null && player.canInteractWithEntity(cornelius, 4.0);
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int l = 0; l < 9; ++l) {
                this.addSlot(new Slot(playerInventory, l + i * 9 + 9, 8 + l * 18, 84 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(Inventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 142));
        }
    }
}
