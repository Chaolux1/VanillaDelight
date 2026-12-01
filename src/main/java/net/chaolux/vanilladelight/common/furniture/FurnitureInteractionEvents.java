package net.chaolux.vanilladelight.common.furniture;

import net.chaolux.vanilladelight.common.block.ModularFurnitureBlock;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "vanilladelight", bus = Bus.FORGE)
public class FurnitureInteractionEvents {
    private FurnitureInteractionEvents() {

    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if(!event.getEntity().isShiftKeyDown()) return;
        BlockEntity blockEntity=event.getLevel().getBlockEntity(event.getPos());
        if(!(blockEntity instanceof FurnitureAppearanceHolder furnitureAppearanceHolder)) return;
        ItemStack itemStack=event.getItemStack();
        if(itemStack.getItem() instanceof BlockItem && FurnitureInteractionHandler.isFunctions(blockEntity,event.getHitVec())) return;
        boolean material=!furnitureAppearanceHolder.isAppearanceLocked() && itemStack.getItem() instanceof BlockItem && FurnitureInteractionHandler.resolveSection(blockEntity.getBlockState(),event.getPos(),event.getHitVec(),furnitureAppearanceHolder.getFurnitureAppearance(),furnitureAppearanceHolder.getFurnitureAppearance().definition()).isPresent();
        boolean wax=furnitureAppearanceHolder.isAppearanceLocked() && (itemStack.getItem() instanceof AxeItem || itemStack.canPerformAction(ToolActions.AXE_WAX_OFF) || itemStack.canPerformAction(ToolActions.AXE_SCRAPE));
        if(!material && !wax) return;
        event.setUseBlock(Event.Result.ALLOW);
        event.setUseItem(Event.Result.DENY);
    }

}
