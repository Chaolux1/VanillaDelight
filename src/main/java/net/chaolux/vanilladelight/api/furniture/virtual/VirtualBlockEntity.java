package net.chaolux.vanilladelight.api.furniture.virtual;

import net.chaolux.vanilladelight.api.furniture.FurnitureMaterial;
import net.chaolux.vanilladelight.api.furniture.behavior.VirtualBehaviorRegistry;
import net.chaolux.vanilladelight.common.block.entity.FurnitureBlockEntity;
import net.chaolux.vanilladelight.common.furniture.FurnitureAppearance;
import net.chaolux.vanilladelight.common.furniture.FurnitureRenderData;
import net.chaolux.vanilladelight.common.furniture.MaterialState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class VirtualBlockEntity {
    private final VirtualBehaviorRegistry virtualBehaviorRegistry;
    private final Map<String,VirtualBlock> stringVirtualBlockMap=new LinkedHashMap<>();
    private boolean value;
    public VirtualBlockEntity(FurnitureBlockEntity furnitureBlockEntity) {
        this((VirtualBehaviorRegistry)furnitureBlockEntity);
    }

    public VirtualBlockEntity(VirtualBehaviorRegistry virtualBehaviorRegistry) {
        this.virtualBehaviorRegistry=virtualBehaviorRegistry;
    }

    private boolean functions(String string) {
        FurnitureAppearance furnitureAppearance=virtualBehaviorRegistry.getFurnitureAppearance();
        return furnitureAppearance.definition().sections().stream().anyMatch(furnitureSection -> furnitureSection.functions() && furnitureSection.material().equals(string) && (furnitureSection.styles().isEmpty() || furnitureSection.styles().contains(furnitureAppearance.style())));
    }

    private boolean isInstallMaterial(VirtualBlock virtualBlock) {
        FurnitureAppearance furnitureAppearance=virtualBehaviorRegistry.getFurnitureAppearance();
        return furnitureAppearance.isInstallMaterial(virtualBlock.string()) && virtualBlock.materialState().equals(furnitureAppearance.material(virtualBlock.string()));
    }

    public boolean isValue(VirtualBlock virtualBlock) {
        Level level=virtualBehaviorRegistry.level();
        return level != null && !virtualBehaviorRegistry.remove() && stringVirtualBlockMap.get(virtualBlock.string()) == virtualBlock && virtualBlock.isCurrent() && !virtualBlock.isFail() && (level.isClientSide || (functions(virtualBlock.string()) && virtualBlock.isMenu()) || virtualBehaviorRegistry.behaviorBlockEntity().register(virtualBlock.string())) && isInstallMaterial(virtualBlock) && (level.isClientSide || FurnitureMaterial.functions(virtualBlock.blockState())) && VirtualBlockBuilder.getVirtualBlockThreadLocal(() -> level.hasChunkAt(virtualBehaviorRegistry.blockPos()) && level.getBlockEntity(virtualBehaviorRegistry.blockPos()) == virtualBehaviorRegistry.setBlockEntity());
    }

    private boolean isVirtual(String string) {
        return functions(string) || virtualBehaviorRegistry.behaviorBlockEntity().register(string);
    }

    @Nullable
    public VirtualBlock get(String string) {
        return stringVirtualBlockMap.get(string);
    }

    public Collection<VirtualBlock> virtualBlockCollection() {
        return List.copyOf(stringVirtualBlockMap.values());
    }

    @Nullable
    public VirtualBlock resolve(String string) {
        Level level=virtualBehaviorRegistry.level();
        if(level == null || level.isClientSide) return stringVirtualBlockMap.get(string);
        FurnitureAppearance furnitureAppearance=virtualBehaviorRegistry.getFurnitureAppearance();
        if(!isVirtual(string) || !furnitureAppearance.isInstallMaterial(string)) return null;
        MaterialState materialState=furnitureAppearance.material(string);
        if(materialState == null || !FurnitureMaterial.functions(materialState.state())) return null;
        VirtualBlock virtualBlock=stringVirtualBlockMap.computeIfAbsent(string,strings -> new VirtualBlock(virtualBehaviorRegistry,strings,materialState));
        if(!virtualBlock.materialState().equals(materialState) || virtualBlock.isFail()) return null;
        if(!virtualBlock.isMenu(virtualBehaviorRegistry.behaviorBlockEntity().register(string))) return null;
        virtualBlock.setCurrent(true);
        return virtualBlock;
    }

    public void tick() {
        Level level=virtualBehaviorRegistry.level();
        if(level == null || level.isClientSide) return;
        FurnitureAppearance furnitureAppearance=virtualBehaviorRegistry.getFurnitureAppearance();
        for(String string : furnitureAppearance.installMaterial().keySet()) {
            if(isVirtual(string)) resolve(string);
        }
        for (VirtualBlock virtualBlock : stringVirtualBlockMap.values()) {
            if(!isVirtual(virtualBlock.string()) || !isInstallMaterial(virtualBlock) || !FurnitureMaterial.functions(virtualBlock.blockState()) || (!virtualBlock.isMenu() && !virtualBehaviorRegistry.behaviorBlockEntity().register(virtualBlock.string()))) {
                if(virtualBlock.isCurrent()) {
                    VirtualMenu.close(virtualBlock);
                    virtualBlock.setCurrent(false);
                }
            } else {
                if(virtualBehaviorRegistry.behaviorBlockEntity().register(virtualBlock.string()) ? virtualBehaviorRegistry.behaviorBlockEntity().ticker(virtualBlock.string()) : functions(virtualBlock.string()) && virtualBlock.isMenu()) virtualBlock.tick();
            }
            if(virtualBlock.isFail()) VirtualMenu.close(virtualBlock);
            value |= virtualBlock.setSyncValue();
        }
        sync();
    }

    public void sync() {
        Level level=virtualBehaviorRegistry.level();
        if(level == null || level.isClientSide) return;
        for(VirtualBlock virtualBlock : stringVirtualBlockMap.values()) value |= virtualBlock.setSyncValue();
        if(value) {
            value=false;
            virtualBehaviorRegistry.sync();
        }
    }

    public ItemStack set(String string,MaterialState materialState,boolean data) {
        VirtualBlock virtualBlock = stringVirtualBlockMap.get(string);
        if (virtualBlock != null) {
            VirtualMenu.close(virtualBlock);
            if (virtualBlock.isChest()) materialState = virtualBlock.materialState();
        }
        CompoundTag compoundTag = virtualBlock == null ? null : virtualBlock.getCompoundTag();
        ItemStack itemStack = materialState.toItemStack();
        if (!data && compoundTag == null) return ItemStack.EMPTY;
        if (compoundTag != null && !BuiltInRegistries.BLOCK.containsKey(materialState.resourceLocation()))
            throw new IllegalStateException("Invalid virtual material " + materialState.resourceLocation());
        if (compoundTag != null) {
            if (itemStack.isEmpty())
                throw new IllegalStateException("Return invalid virtual material " + materialState.resourceLocation());
            compoundTag.remove("x");
            compoundTag.remove("y");
            compoundTag.remove("z");
            itemStack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(compoundTag));
        }
        return itemStack;
    }

    public void remove(String string) {
        VirtualBlock virtualBlock=stringVirtualBlockMap.remove(string);
        if(virtualBlock != null) {
            VirtualMenu.close(virtualBlock);
            virtualBlock.clear();
            value=true;
        }
    }

    public void clear() {
        stringVirtualBlockMap.values().forEach(VirtualBlock::clear);
        stringVirtualBlockMap.clear();
    }

    public void handle() {
        stringVirtualBlockMap.values().forEach(VirtualBlock::handle);
    }

    public CompoundTag save() {
        CompoundTag compoundTag=new CompoundTag();
        stringVirtualBlockMap.forEach(((string, virtualBlock) -> {
            if(virtualBlock.isMenu() || virtualBlock.isChest() || virtualBlock.isFail() || virtualBlock.isCurrent() || virtualBlock.isVirtual()) compoundTag.put(string,virtualBlock.save());
        }));
        return compoundTag;
    }

    public void load(CompoundTag compoundTag) {
        clear();
        for(String string : compoundTag.getAllKeys()) {
            if(compoundTag.contains(string, Tag.TAG_COMPOUND)) stringVirtualBlockMap.put(string,VirtualBlock.load(virtualBehaviorRegistry,string,compoundTag.getCompound(string)));
        }
    }

    public CompoundTag saveClient() {
        CompoundTag compoundTag=new CompoundTag();
        stringVirtualBlockMap.forEach(((string, virtualBlock) -> {
            if(virtualBlock.isCurrent()) compoundTag.put(string,virtualBlock.saveClient());
        }));
        return compoundTag;
    }

    public void loadClient(CompoundTag compoundTag) {
        for(String string : new ArrayList<>(stringVirtualBlockMap.keySet())) {
            if(!compoundTag.contains(string,Tag.TAG_COMPOUND)) remove(string);
        }
        for (String string : compoundTag.getAllKeys()) {
            if(!compoundTag.contains(string,Tag.TAG_COMPOUND)) continue;
            CompoundTag tag=compoundTag.getCompound(string);
            MaterialState materialState=MaterialState.load(tag.getCompound("VirtualMaterialState"));
            VirtualBlock virtualBlock=stringVirtualBlockMap.get(string);
            if(virtualBlock == null || !virtualBlock.materialState().equals(materialState)) {
                remove(string);
                virtualBlock=new VirtualBlock(virtualBehaviorRegistry,string,materialState);
                stringVirtualBlockMap.put(string,virtualBlock);
            }
            virtualBlock.loadClient(tag);
        }
    }

    public FurnitureRenderData furnitureRenderData(boolean data) {
        FurnitureRenderData furnitureRenderData=virtualBehaviorRegistry.getFurnitureAppearance().renderData(data);
        Map<String,MaterialState> stringMaterialStateMap=new LinkedHashMap<>(furnitureRenderData.materialStateMap());
        for(VirtualBlock virtualBlock : stringVirtualBlockMap.values()) {
            if(virtualBlock.isCurrent()) stringMaterialStateMap.put(virtualBlock.string(),MaterialState.from(virtualBlock.blockState()));
        }
        return new FurnitureRenderData(furnitureRenderData.id(),furnitureRenderData.style(),stringMaterialStateMap,furnitureRenderData.open(),furnitureRenderData.cuttingBoardSurface(),furnitureRenderData.stringSet());
    }

    public List<ItemStack> dropItems(String string, MaterialState materialState, boolean data) {
        ItemStack itemStack=set(string,materialState,data);
        if(itemStack.isEmpty()) return List.of();
        CustomData customData=itemStack.get(DataComponents.BLOCK_ENTITY_DATA);
        CompoundTag compoundTag=customData == null ? null : customData.copyTag();
        if(compoundTag == null) return List.of(itemStack);
        if(!materialState.resourceLocation().getNamespace().equals("minecraft") || !compoundTag.getString("id").startsWith("minecraft:")) return List.of(itemStack);
        if(compoundTag.contains("LootTable") || !compoundTag.getCompound("ForgeCaps").isEmpty() || !compoundTag.getCompound("ForgeData").isEmpty() || !compoundTag.getCompound("NeoForgeData").isEmpty() || !compoundTag.getCompound("neoforge:attachments").isEmpty() || !compoundTag.getCompound("components").isEmpty()) return List.of(itemStack);
        if(compoundTag.getString("id").equals("minecraft:beehive") && compoundTag.contains("Bees",Tag.TAG_LIST) && compoundTag.getList("Bees",Tag.TAG_COMPOUND).isEmpty()) {
            compoundTag=compoundTag.copy();
            compoundTag.remove("Bees");
        }
        if(!compoundTag.contains("Items",Tag.TAG_LIST)) {
            CompoundTag tag=compoundTag.copy();
            tag.remove("id");
            tag.remove("ForgeCaps");
            tag.remove("ForgeData");
            tag.remove("NeoForgeData");
            tag.remove("neoforge:attachments");
            tag.remove("components");
            if(!tag.isEmpty()) return List.of(itemStack);
        }
        List<ItemStack> itemStackList=new ArrayList<>();
        ListTag listTag=compoundTag.getList("Items",Tag.TAG_COMPOUND);
        for(int index=0;index < listTag.size();index++) {
            ItemStack stack=ItemStack.parse(virtualBehaviorRegistry.level().registryAccess(),listTag.getCompound(index)).orElse(ItemStack.EMPTY);
            if(!stack.isEmpty()) {
              itemStackList.add(stack);
            } else {
                return List.of(itemStack);
            }
        }
        itemStack.remove(DataComponents.BLOCK_ENTITY_DATA);
        if(data) itemStackList.add(itemStack);
        return itemStackList;
    }
}


