package net.chaolux.vanilladelight.api.furniture.behavior;

import com.mojang.logging.LogUtils;
import net.chaolux.vanilladelight.ServerConfig;
import net.chaolux.vanilladelight.api.furniture.FurnitureMaterial;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlockBuilder;
import net.chaolux.vanilladelight.common.furniture.MaterialState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.slf4j.Logger;

import java.util.*;
import java.util.function.Consumer;

public class BehaviorBlockEntity {
    private static final Logger LOGGER= LogUtils.getLogger();
    private final VirtualBehaviorRegistry virtualBehaviorRegistry;
    private final Map<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorMap=new LinkedHashMap<>();
    private final Map<String,Boolean> stringBooleanMap=new LinkedHashMap<>();
    private final Set<ResourceLocation> resourceLocationSet=new HashSet<>();
    private CompoundTag compoundTag=new CompoundTag();
    private long data = -1;
    public BehaviorBlockEntity(VirtualBehaviorRegistry virtualBehaviorRegistry) {
        this.virtualBehaviorRegistry=virtualBehaviorRegistry;
    }

    public boolean register(String string) {
        return stringBooleanMap.containsKey(string);
    }

    public boolean ticker(String string) {
        return Boolean.TRUE.equals(stringBooleanMap.get(string));
    }

    public boolean server() {
        return virtualBehaviorRegistry.level() != null && !virtualBehaviorRegistry.level().isClientSide;
    }

    private BehaviorBuilder behaviorBuilder(ResourceLocation resourceLocation) {
        String string=resourceLocation.toString();
        if(!compoundTag.contains(string,10)) compoundTag.put(string,new CompoundTag());
        return new BehaviorBuilder(virtualBehaviorRegistry,compoundTag.getCompound(string));
    }

    private void fail(ResourceLocation resourceLocation,Throwable throwable) {
        if(resourceLocationSet.add(resourceLocation)) LOGGER.error("Invalid modular behavior {} {}",resourceLocation,virtualBehaviorRegistry.blockPos(),throwable);
        virtualBehaviorRegistry.setChange();
    }

    public void set() {
        if(!server()) return;
        if(data != BehaviorRegistry.getValue()) {
            data=BehaviorRegistry.getValue();
            resourceLocationSet.clear();
        }
        if(resourceLocationModularBehaviorMap.isEmpty() && stringBooleanMap.isEmpty() && BehaviorRegistry.modularBehaviorMap().isEmpty()) return;
        Map<ResourceLocation,ModularBehavior> modularBehaviorMap=new LinkedHashMap<>();
        Map<ResourceLocation,Map<String,Boolean>> resourceLocationMapMap=new LinkedHashMap<>();
        Map<String,Boolean> booleanMap=new LinkedHashMap<>();
        for(Map.Entry<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorEntry : (ServerConfig.SPEC.isLoaded() && ServerConfig.ENABLE_BLOCK_BEHAVIOR.get() ? BehaviorRegistry.modularBehaviorMap() : Map.<ResourceLocation,ModularBehavior>of()).entrySet()) {
            ResourceLocation resourceLocation=resourceLocationModularBehaviorEntry.getKey();
            ModularBehavior modularBehavior=resourceLocationModularBehaviorEntry.getValue();
            if(resourceLocationSet.contains(resourceLocation)) continue;
            try {
                if(!modularBehavior.matches(virtualBehaviorRegistry.getFurnitureAppearance().id())) continue;
                BehaviorBuilder behaviorBuilder=behaviorBuilder(resourceLocation);
                if(!modularBehavior.value(behaviorBuilder)) continue;
                Map<String,Boolean> map=Map.copyOf(modularBehavior.map(behaviorBuilder));
                boolean value=true;
                for(String string : map.keySet()) {
                    MaterialState materialState=behaviorBuilder.furnitureAppearance().material(string);
                    if(!behaviorBuilder.furnitureAppearance().isInstallMaterial(string) || materialState == null || !FurnitureMaterial.functions(materialState.state()) || !FurnitureMaterial.material(behaviorBuilder.furnitureAppearance().id(),materialState.state())) {
                        value=false;
                        break;
                    }
                }
                if(!value) continue;
                modularBehaviorMap.put(resourceLocation,modularBehavior);
                resourceLocationMapMap.put(resourceLocation,map);
                map.forEach(((string, booleans) -> booleanMap.merge(string,booleans,(booleanValue,booleanData) -> booleanValue || booleanData)));
            } catch (Throwable throwable) {
                fail(resourceLocation,throwable);
            }
        }
        for (Map.Entry<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorEntry : new ArrayList<>(resourceLocationModularBehaviorMap.entrySet())) {
            if(modularBehaviorMap.get(resourceLocationModularBehaviorEntry.getKey()) != resourceLocationModularBehaviorEntry.getValue()) {
                get(resourceLocationModularBehaviorEntry.getKey(),resourceLocationModularBehaviorEntry.getValue()::setPrevious);
                resourceLocationModularBehaviorMap.remove(resourceLocationModularBehaviorEntry.getKey());
            }
        }
        stringBooleanMap.clear();
        stringBooleanMap.putAll(booleanMap);
        Set<String> stringSet=new HashSet<>();
        for(String string : stringBooleanMap.keySet()) {
            if(virtualBehaviorRegistry.virtualBlockEntity().resolve(string) == null) stringSet.add(string);
        }
        modularBehaviorMap.keySet().removeIf(resourceLocation -> resourceLocationMapMap.get(resourceLocation).keySet().stream().anyMatch(stringSet::contains));
        for(Map.Entry<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorEntry : new ArrayList<>(resourceLocationModularBehaviorMap.entrySet())) {
            if(modularBehaviorMap.get(resourceLocationModularBehaviorEntry.getKey()) != resourceLocationModularBehaviorEntry.getValue()) {
                get(resourceLocationModularBehaviorEntry.getKey(),resourceLocationModularBehaviorEntry.getValue()::setPrevious);
                resourceLocationModularBehaviorMap.remove(resourceLocationModularBehaviorEntry.getKey());
            }
        }
        stringBooleanMap.clear();
        for(ResourceLocation resourceLocation : modularBehaviorMap.keySet()) {
            resourceLocationMapMap.get(resourceLocation).forEach(((string, booleans) -> stringBooleanMap.merge(string,booleans,(booleanValue,booleanData) -> booleanValue || booleanData)));
        }
        for (Map.Entry<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorEntry : modularBehaviorMap.entrySet()) {
            if(resourceLocationModularBehaviorMap.putIfAbsent(resourceLocationModularBehaviorEntry.getKey(),resourceLocationModularBehaviorEntry.getValue()) == null) get(resourceLocationModularBehaviorEntry.getKey(),resourceLocationModularBehaviorEntry.getValue()::setCurrent);
        }
    }

    private void get(ResourceLocation resourceLocation, Consumer<BehaviorBuilder> behaviorBuilderConsumer) {
        try {
            behaviorBuilderConsumer.accept(behaviorBuilder(resourceLocation));
        } catch (Throwable throwable) {
            fail(resourceLocation,throwable);
        }
    }

    public void tick() {
        if(!server()) return;
        for(Map.Entry<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorEntry : new ArrayList<>(resourceLocationModularBehaviorMap.entrySet())) {
            if(!resourceLocationSet.contains(resourceLocationModularBehaviorEntry.getKey())) get(resourceLocationModularBehaviorEntry.getKey(),resourceLocationModularBehaviorEntry.getValue()::tick);
        }
    }

    public InteractionResult use(String string, Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
        if(!server() || player.isSpectator() || player.isShiftKeyDown() || interactionHand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        set();
        for(Map.Entry<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorEntry : new ArrayList<>(resourceLocationModularBehaviorMap.entrySet())) {
            if(resourceLocationSet.contains(resourceLocationModularBehaviorEntry.getKey())) continue;
            try {
                InteractionResult interactionResult=resourceLocationModularBehaviorEntry.getValue().use(behaviorBuilder(resourceLocationModularBehaviorEntry.getKey()),string,player,interactionHand,blockHitResult);
                if(interactionResult != InteractionResult.PASS) return interactionResult;
            } catch (Throwable throwable) {
                fail(resourceLocationModularBehaviorEntry.getKey(),throwable);
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.PASS;
    }

    public void handle() {
        if(server()) {
            for (Map.Entry<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorEntry : resourceLocationModularBehaviorMap.entrySet()) {
                get(resourceLocationModularBehaviorEntry.getKey(),resourceLocationModularBehaviorEntry.getValue()::handle);
            }
        }
        resourceLocationModularBehaviorMap.clear();
        stringBooleanMap.clear();
    }

    public void remove() {
        if(server()) {
            for (Map.Entry<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorEntry : resourceLocationModularBehaviorMap.entrySet()) {
                get(resourceLocationModularBehaviorEntry.getKey(),resourceLocationModularBehaviorEntry.getValue()::remove);
                get(resourceLocationModularBehaviorEntry.getKey(),resourceLocationModularBehaviorEntry.getValue()::setPrevious);
            }
        }
        resourceLocationModularBehaviorMap.clear();
        stringBooleanMap.clear();
    }

    public static int transferItem(VirtualBehaviorRegistry virtualBehaviorRegistry, IItemHandler iItemHandler, int value, IItemHandler itemHandler, int data) {
        if(virtualBehaviorRegistry.level() == null || virtualBehaviorRegistry.level().isClientSide || data <= 0 || iItemHandler == null || itemHandler == null || iItemHandler == itemHandler) return 0;
        if(iItemHandler instanceof BehaviorInteractionHandler behaviorInteractionHandler && itemHandler instanceof BehaviorInteractionHandler interactionHandler && behaviorInteractionHandler.object() == interactionHandler.object()) return 0;
        if(value < 0 || value >= iItemHandler.getSlots()) return 0;
        ItemStack itemStack=iItemHandler.extractItem(value,data,true);
        if(itemStack.isEmpty()) return 0;
        ItemStack stack= ItemHandlerHelper.insertItemStacked(itemHandler,itemStack.copy(),true);
        int index=itemStack.getCount() - stack.getCount();
        if(index <= 0) return 0;
        ItemStack itemStacks=iItemHandler.extractItem(value,index,false);
        if(itemStacks.isEmpty()) return 0;
        ItemStack stacks=ItemHandlerHelper.insertItemStacked(itemHandler,itemStacks.copy(),false);
        int transfer=itemStacks.getCount() - stacks.getCount();
        if(!stacks.isEmpty()) {
            stacks=iItemHandler.insertItem(value,stacks,false);
            if(!stacks.isEmpty()) stacks=ItemHandlerHelper.insertItemStacked(iItemHandler,stacks,false);
            if(!stacks.isEmpty()) Containers.dropItemStack(virtualBehaviorRegistry.level(),virtualBehaviorRegistry.blockPos().getX() + 0.5,virtualBehaviorRegistry.blockPos().getY() + 0.5,virtualBehaviorRegistry.blockPos().getZ() + 0.5,stacks);
        }
        VirtualBlockBuilder.getVirtualBlockThreadLocal(virtualBehaviorRegistry::setChange);
        return transfer;
    }

    public CompoundTag save() {
        CompoundTag tag=compoundTag.copy();
        for(String string : new ArrayList<>(tag.getAllKeys())) {
            if(compoundTag.getCompound(string).isEmpty()) tag.remove(string);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        resourceLocationModularBehaviorMap.clear();
        stringBooleanMap.clear();;
        data = -1;
        resourceLocationSet.clear();
        compoundTag=tag.copy();
    }

    public ItemStack output(ItemStack itemStack) {
        if(!server()) return itemStack;
        for(Map.Entry<ResourceLocation,ModularBehavior> resourceLocationModularBehaviorEntry : new ArrayList<>(resourceLocationModularBehaviorMap.entrySet())) {
            if(itemStack.isEmpty()) break;
            if(resourceLocationSet.contains(resourceLocationModularBehaviorEntry.getKey())) continue;
            itemStack=Objects.requireNonNull(resourceLocationModularBehaviorEntry.getValue().output(behaviorBuilder(resourceLocationModularBehaviorEntry.getKey()),itemStack));
        }
        return itemStack;
    }
}
