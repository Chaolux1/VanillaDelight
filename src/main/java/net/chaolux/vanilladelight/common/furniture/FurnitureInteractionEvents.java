package net.chaolux.vanilladelight.common.furniture;

import net.chaolux.vanilladelight.common.block.ModularFurnitureBlock;
import net.chaolux.vanilladelight.common.block.entity.ModularCuttingBoardBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import vectorwing.farmersdelight.common.tag.CommonTags;

import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = "vanilladelight", bus = Bus.FORGE)
public class FurnitureInteractionEvents {
    private static final Map<Player,Long> MAP=new WeakHashMap<>();
    private FurnitureInteractionEvents() {

    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if(!event.getEntity().isShiftKeyDown()) return;
        BlockEntity blockEntity=event.getLevel().getBlockEntity(event.getPos());
        if(!(blockEntity instanceof FurnitureAppearanceHolder furnitureAppearanceHolder)) return;
        ItemStack itemStack=event.getItemStack();
        if(itemStack.getItem() instanceof BlockItem && FurnitureInteractionHandler.isFunctions(blockEntity,event.getHitVec())) return;
        boolean material=!furnitureAppearanceHolder.isAppearanceLocked() && itemStack.getItem() instanceof BlockItem && FurnitureInteractionHandler.resolveSection(blockEntity.getBlockState(),event.getPos(),event.getHitVec(),furnitureAppearanceHolder.getFurnitureAppearance(),furnitureAppearanceHolder.getFurnitureAppearance().definition()).filter(furnitureSection -> !FurnitureInteractionHandler.isBody(blockEntity.getBlockState(),furnitureSection,event.getHitVec())).isPresent();
        boolean wax=furnitureAppearanceHolder.isAppearanceLocked() && (itemStack.getItem() instanceof AxeItem || itemStack.canPerformAction(ToolActions.AXE_WAX_OFF) || itemStack.canPerformAction(ToolActions.AXE_SCRAPE));
        if(!material && !wax) return;
        event.setUseBlock(Event.Result.ALLOW);
        event.setUseItem(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock leftClickBlock) {
        if(leftClickBlock.getEntity().isSpectator() || !leftClickBlock.getEntity().getAbilities().mayBuild) return;
        ItemStack itemStack=leftClickBlock.getEntity().getMainHandItem();
        if(!itemStack.is(CommonTags.Items.TOOLS_KNIVES) && !itemStack.is(Items.SHEARS)) return;
        if(!(leftClickBlock.getLevel().getBlockEntity(leftClickBlock.getPos()) instanceof ModularCuttingBoardBlockEntity modularCuttingBoardBlockEntity)) return;
        if(!modularCuttingBoardBlockEntity.isEmpty() || modularCuttingBoardBlockEntity.getFurnitureAppearance().isLocked()) return;
        leftClickBlock.setUseBlock(Event.Result.DENY);
        leftClickBlock.setUseItem(Event.Result.DENY);
        leftClickBlock.setCanceled(true);
        if(leftClickBlock.getLevel().isClientSide || leftClickBlock.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        long value=leftClickBlock.getLevel().getGameTime();
        Long data=MAP.get(leftClickBlock.getEntity());
        if(data != null && value >= data && value - data < 4) return;
        MAP.put(leftClickBlock.getEntity(),value);
        if(modularCuttingBoardBlockEntity.isSurface(leftClickBlock.getEntity().isShiftKeyDown())) {
            leftClickBlock.getLevel().playSound(null, leftClickBlock.getPos(), SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.65f, 1.1f);
            leftClickBlock.getEntity().displayClientMessage(Component.translatable("message.vanilladelight.modular_cutting_board.surface", Component.translatable(modularCuttingBoardBlockEntity.getFurnitureAppearance().cuttingBoardSurface().translationKey())), true);
        }
    }
}
