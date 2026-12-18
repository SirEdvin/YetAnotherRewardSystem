package site.siredvin.yars.forge;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import site.siredvin.yars.common.block.AutomaticRewardBoxBlockEntity;

public record AutomaticRewardBoxHandler(AutomaticRewardBoxBlockEntity box) implements IItemHandler {
    @Override
    public int getSlots() {
        return AutomaticRewardBoxBlockEntity.SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < getSlots() ? box.getItem(slot) : ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return box.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot >= 0
                && slot < AutomaticRewardBoxBlockEntity.PAYMENT_SLOTS
                && box.canPlaceItem(slot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !isItemValid(slot, stack)) return stack;
        ItemStack stored = box.getItem(slot);
        if (!stored.isEmpty() && !ItemStack.isSameItemSameTags(stored, stack)) return stack;
        int moved = Math.min(stack.getCount(), Math.min(box.getMaxStackSize(), stack.getMaxStackSize()) - stored.getCount());
        if (moved <= 0) return stack;
        if (!simulate) {
            ItemStack replacement = stored.isEmpty() ? stack.copyWithCount(moved) : stored.copy();
            if (!stored.isEmpty()) replacement.grow(moved);
            box.setItem(slot, replacement);
        }
        return moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return box.extractOutput(slot, amount, simulate);
    }
}
