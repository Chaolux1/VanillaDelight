package net.chaolux.vanilladelight.api.furniture.virtual;

import net.chaolux.vanilladelight.api.furniture.FurnitureMaterial;
import net.chaolux.vanilladelight.common.block.entity.FurnitureBlockEntity;
import net.chaolux.vanilladelight.common.furniture.FurnitureAppearance;
import net.chaolux.vanilladelight.common.furniture.FurnitureRenderData;
import net.chaolux.vanilladelight.common.furniture.MaterialState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class VirtualBlockEntity {
    private final FurnitureBlockEntity furnitureBlockEntity;
    private final Map<String,VirtualBlock> stringVirtualBlockMap=new LinkedHashMap<>();
    private boolean value;
    public VirtualBlockEntity(FurnitureBlockEntity furnitureBlockEntity) {
        this.furnitureBlockEntity=furnitureBlockEntity;
    }

    private boolean functions(String string) {
        FurnitureAppearance furnitureAppearance=furnitureBlockEntity.getFurnitureAppearance();
        return furnitureAppearance.definition().sections().stream().anyMatch(furnitureSection -> furnitureSection.functions() && furnitureSection.material().equals(string) && (furnitureSection.styles().isEmpty() || furnitureSection.styles().contains(furnitureAppearance.style())));
    }

    private boolean isInstallMaterial(VirtualBlock virtualBlock) {
        FurnitureAppearance furnitureAppearance=furnitureBlockEntity.getFurnitureAppearance();
        return furnitureAppearance.isInstallMaterial(virtualBlock.string()) && virtualBlock.materialState().equals(furnitureAppearance.material(virtualBlock.string()));
    }

    public boolean isValue(VirtualBlock virtualBlock) {
        Level level=furnitureBlockEntity.getLevel();
        return level != null && !furnitureBlockEntity.isRemoved() && stringVirtualBlockMap.get(virtualBlock.string()) == virtualBlock && virtualBlock.isCurrent() && !virtualBlock.isFail() && functions(virtualBlock.string()) && isInstallMaterial(virtualBlock) && (level.isClientSide || FurnitureMaterial.functions(virtualBlock.blockState())) && VirtualBlockBuilder.getVirtualBlockThreadLocal(() -> level.hasChunkAt(furnitureBlockEntity.getBlockPos()) && level.getBlockEntity(furnitureBlockEntity.getBlockPos()) == furnitureBlockEntity);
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
        Level level=furnitureBlockEntity.getLevel();
        if(level == null || level.isClientSide) return stringVirtualBlockMap.get(string);
        FurnitureAppearance furnitureAppearance=furnitureBlockEntity.getFurnitureAppearance();
        if(!functions(string) || !furnitureAppearance.isInstallMaterial(string)) return null;
        MaterialState materialState=furnitureAppearance.material(string);
        if(materialState == null || !FurnitureMaterial.functions(materialState.state())) return null;
        VirtualBlock virtualBlock=stringVirtualBlockMap.computeIfAbsent(string,strings -> new VirtualBlock(furnitureBlockEntity,strings,materialState));
        if(!virtualBlock.materialState().equals(materialState) || virtualBlock.isFail()) return null;
        if(!virtualBlock.menu()) return null;
        virtualBlock.setCurrent(true);
        return virtualBlock;
    }

    public void tick() {
        Level level=furnitureBlockEntity.getLevel();
        if(level == null || level.isClientSide) return;
        FurnitureAppearance furnitureAppearance=furnitureBlockEntity.getFurnitureAppearance();
        for(String string : furnitureAppearance.installMaterial().keySet()) {
            if(functions(string)) resolve(string);
        }
        for (VirtualBlock virtualBlock : stringVirtualBlockMap.values()) {
            if(!functions(virtualBlock.string()) || !isInstallMaterial(virtualBlock) || !FurnitureMaterial.functions(virtualBlock.blockState())) {
                if(virtualBlock.isCurrent()) {
                    VirtualMenu.close(virtualBlock);
                    virtualBlock.setCurrent(false);
                }
            } else {
                virtualBlock.tick();
            }
            if(virtualBlock.isFail()) VirtualMenu.close(virtualBlock);
            value |= virtualBlock.setSyncValue();
        }
        sync();
    }

    public void sync() {
        Level level=furnitureBlockEntity.getLevel();
        if(level == null || level.isClientSide) return;
        for(VirtualBlock virtualBlock : stringVirtualBlockMap.values()) value |= virtualBlock.setSyncValue();
        if(value) {
            value=false;
            furnitureBlockEntity.sync();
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
            itemStack.addTagElement("BlockEntityTag", compoundTag);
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
            if(virtualBlock.isMenu() || virtualBlock.isChest() || virtualBlock.isFail()) compoundTag.put(string,virtualBlock.save());
        }));
        return compoundTag;
    }

    public void load(CompoundTag compoundTag) {
        clear();
        for(String string : compoundTag.getAllKeys()) {
            if(compoundTag.contains(string, Tag.TAG_COMPOUND)) stringVirtualBlockMap.put(string,VirtualBlock.load(furnitureBlockEntity,string,compoundTag.getCompound(string)));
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
                virtualBlock=new VirtualBlock(furnitureBlockEntity,string,materialState);
                stringVirtualBlockMap.put(string,virtualBlock);
            }
            virtualBlock.loadClient(tag);
        }
    }

    public FurnitureRenderData furnitureRenderData(boolean data) {
        FurnitureRenderData furnitureRenderData=furnitureBlockEntity.getFurnitureAppearance().renderData(data);
        Map<String,MaterialState> stringMaterialStateMap=new LinkedHashMap<>(furnitureRenderData.materialStateMap());
        for(VirtualBlock virtualBlock : stringVirtualBlockMap.values()) {
            if(virtualBlock.isCurrent()) stringMaterialStateMap.put(virtualBlock.string(),MaterialState.from(virtualBlock.blockState()));
        }
        return new FurnitureRenderData(furnitureRenderData.id(),furnitureRenderData.style(),stringMaterialStateMap,furnitureRenderData.open());
    }

    public List<ItemStack> dropItems(String string, MaterialState materialState, boolean data) {
        ItemStack itemStack=set(string,materialState,data);
        if(itemStack.isEmpty()) return List.of();
        CompoundTag compoundTag=itemStack.getTagElement("BlockEntityTag");
        if(compoundTag == null) return List.of(itemStack);
        if(!materialState.resourceLocation().getNamespace().equals("minecraft") || !compoundTag.getString("id").startsWith("minecraft:")) return List.of(itemStack);
        if(compoundTag.contains("LootTable") || !compoundTag.getCompound("ForgeCaps").isEmpty() || !compoundTag.getCompound("ForgeData").isEmpty()) return List.of(itemStack);
        if(!compoundTag.contains("Items",Tag.TAG_LIST)) {
            CompoundTag tag=compoundTag.copy();
            tag.remove("id");
            tag.remove("ForgeCaps");
            tag.remove("ForgeData");
            if(!tag.isEmpty()) return List.of(itemStack);
        }
        List<ItemStack> itemStackList=new ArrayList<>();
        ListTag listTag=compoundTag.getList("Items",Tag.TAG_COMPOUND);
        for(int index=0;index < listTag.size();index++) {
            ItemStack stack=ItemStack.of(listTag.getCompound(index));
            if(!stack.isEmpty()) {
              itemStackList.add(stack);
            } else {
                return List.of(itemStack);
            }
        }
        itemStack.removeTagKey("BlockEntityTag");
        if(data) itemStackList.add(itemStack);
        return itemStackList;
    }
}


