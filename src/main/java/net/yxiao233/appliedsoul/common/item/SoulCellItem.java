package net.yxiao233.appliedsoul.common.item;

import appeng.api.storage.StorageCells;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.core.localization.PlayerMessages;
import appeng.items.AEBaseItem;
import appeng.items.storage.StorageTier;
import appeng.recipes.game.StorageCellDisassemblyRecipe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.yxiao233.appliedsoul.common.me.cell.SoulCellHandler;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class SoulCellItem extends AEBaseItem {
    private final StorageTier tier;
    public SoulCellItem(Properties properties, StorageTier tier) {
        super(properties);
        this.tier = tier;
    }
    public StorageTier getTier() {
        return tier;
    }

    public long getTotalBytes() {
        return 10240 * (long) Math.pow(4, tier.index() - 1);
    }

    public double getIdleDrain() {
        return tier.idleDrain();
    }

    public IUpgradeInventory getUpgrades(ItemStack stack) {
        return UpgradeInventories.forItem(stack, 1);
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand usedHand) {
        if (disassemble(player.getItemInHand(usedHand), level, player)) return InteractionResult.SUCCESS;
        return super.use(level, player, usedHand);
    }
    @NotNull
    @Override
    public InteractionResult onItemUseFirst(@NotNull ItemStack stack, UseOnContext context) {
        return disassemble(stack, context.getLevel(), context.getPlayer())
                ? InteractionResult.SUCCESS
                : InteractionResult.PASS;
    }

    private boolean disassemble(ItemStack stack, Level level, Player player) {
        if (player != null && player.isShiftKeyDown()) {
            if (!(level instanceof ServerLevel server)) {
                return false;
            }

            var disassembledStacks = StorageCellDisassemblyRecipe.getDisassemblyResult(server, stack.getItem());

            if (disassembledStacks.isEmpty()) {
                return false;
            }

            var playerInv = player.getInventory();
            var cellInv = StorageCells.getCellInventory(stack, null);

            if (cellInv != null && playerInv.getSelectedItem() == stack) {
                if (cellInv.getAvailableStacks().isEmpty()) {
                    playerInv.setItem(playerInv.getSelectedSlot(), ItemStack.EMPTY);

                    for (var upgrade : getUpgrades(stack)) {
                        playerInv.placeItemBackInInventory(upgrade);
                    }

                    for (var disassembled : disassembledStacks) {
                        playerInv.placeItemBackInInventory(disassembled);
                    }

                    return true;
                } else {
                    player.sendOverlayMessage(PlayerMessages.OnlyEmptyCellsCanBeDisassembled.text());
                }
            }
        }

        return false;
    }

    @NotNull
    @Override
    public Optional<TooltipComponent> getTooltipImage(@NotNull ItemStack stack) {
        return SoulCellHandler.INSTANCE.getTooltipImage(stack);
    }
}
