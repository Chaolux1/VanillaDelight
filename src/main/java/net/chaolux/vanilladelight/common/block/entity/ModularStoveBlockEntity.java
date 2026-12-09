package net.chaolux.vanilladelight.common.block.entity;

import net.chaolux.vanilladelight.api.furniture.FurnitureDefintion;
import net.chaolux.vanilladelight.api.furniture.FurnitureMaterial;
import net.chaolux.vanilladelight.api.furniture.FurnitureRegistry;
import net.chaolux.vanilladelight.api.furniture.behavior.BehaviorBlockEntity;
import net.chaolux.vanilladelight.api.furniture.behavior.VirtualBehaviorRegistry;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlockEntity;
import net.chaolux.vanilladelight.common.furniture.FurnitureAppearance;
import net.chaolux.vanilladelight.common.furniture.FurnitureAppearanceHolder;
import net.chaolux.vanilladelight.common.furniture.FurnitureDefintionProvider;
import net.chaolux.vanilladelight.common.furniture.MaterialState;
import net.chaolux.vanilladelight.registry.block.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class ModularStoveBlockEntity extends CommonStoveBlockEntity implements VirtualBehaviorRegistry {
    private final FurnitureAppearance furnitureApperance;
    private final VirtualBlockEntity virtualBlockEntity=new VirtualBlockEntity(this);
    private final BehaviorBlockEntity behaviorBlockEntity=new BehaviorBlockEntity(this);
    private boolean isRemove;

    public ModularStoveBlockEntity(BlockPos blockPos, BlockState blockState) {
        super(ModBlockEntityTypes.MODULAR_STOVE.get(),blockPos,blockState);
        this.furnitureApperance=new FurnitureAppearance(this.resolve(blockState));
    }

    @Override
    public FurnitureAppearance getFurnitureAppearance() {
        return this.furnitureApperance;
    }

    @Override
    public boolean setMaterial(String string,BlockState blockState) {
        return material(string,blockState,true);
    }

    @Override
    public boolean material(String string,BlockState blockState,boolean value) {
        if(furnitureApperance.isLocked() || !furnitureApperance.definition().defaultMaterialState().containsKey(string) || !FurnitureMaterial.material(furnitureApperance.id(),blockState)) return false;
        MaterialState materialState=furnitureApperance.material(string);
        boolean data=furnitureApperance.isInstallMaterial(string);
        if(data && MaterialState.from(blockState).equals(materialState)) return false;
        VirtualBlock virtualBlock=virtualBlockEntity.get(string);
        if(virtualBlock != null && virtualBlock.isChest() && (!data || !virtualBlock.materialState().equals(materialState))) return false;
        List<ItemStack> itemStackList=List.of();
        if(data && level != null && !level.isClientSide) {
            try {
                itemStackList=virtualBlockEntity.dropItems(string,materialState,value);
            } catch (RuntimeException runtimeException) {
                return false;
            }
        }
        if(!furnitureApperance.setMaterial(string,blockState)) return false;
        virtualBlockEntity.remove(string);
        if(level != null && !level.isClientSide) {
            dropItems(itemStackList);
            behaviorBlockEntity.set();
            virtualBlockEntity.resolve(string);
        }
        syncAppearance();
        return true;
    }

    @Override
    public String cycleStyle() {
        String string=this.furnitureApperance.cycleStyle();
        this.syncAppearance();
        return string;
    }

    @Override
    public boolean isAppearanceLocked() {
        return this.furnitureApperance.isLocked();
    }

    @Override
    public boolean lockAppearance() {
        if(!this.furnitureApperance.lock()) return false;
        this.syncAppearance();
        return true;
    }

    @Override
    public boolean unlockAppearance() {
        if(!this.furnitureApperance.unlock()) return false;
        this.syncAppearance();
        return true;
    }

    @Override
    public void loadAdditional(CompoundTag compoundTag, HolderLookup.Provider provider) {
        super.loadAdditional(compoundTag,provider);
        this.loadFurnitureData(compoundTag);
        if(this.level != null && this.level.isClientSide) {
            virtualBlockEntity.loadClient(compoundTag.getCompound("VirtualEntity"));
            this.refreshClientModel();
        } else {
            virtualBlockEntity.load(compoundTag.getCompound("VirtualEntity"));
            behaviorBlockEntity.load(compoundTag.getCompound("ModularBehavior"));
        }
    }

    @Override
    public void saveAdditional(CompoundTag compoundTag,HolderLookup.Provider provider) {
        super.saveAdditional(compoundTag,provider);
        compoundTag.put("Furniture",this.furnitureApperance.save());
        compoundTag.put("VirtualEntity",virtualBlockEntity.save());
        compoundTag.put("ModularBehavior",behaviorBlockEntity.save());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag compoundTag=super.getUpdateTag(provider);
        compoundTag.put("Furniture",this.furnitureApperance.save());
        compoundTag.put("VirtualEntity",virtualBlockEntity.saveClient());
        compoundTag.remove("ModularBehavior");
        return compoundTag;
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection,ClientboundBlockEntityDataPacket clientboundBlockEntityDataPacket,HolderLookup.Provider provider) {
        CompoundTag compoundTag=clientboundBlockEntityDataPacket.getTag();
        if(compoundTag != null) this.handleUpdateTag(compoundTag,provider);
    }

    @Override
    public void handleUpdateTag(CompoundTag compoundTag,HolderLookup.Provider provider) {
        super.handleUpdateTag(compoundTag,provider);
        this.loadFurnitureData(compoundTag);
        virtualBlockEntity.loadClient(compoundTag.getCompound("VirtualEntity"));
        this.refreshClientModel();
    }

    @Override
    public @NotNull ModelData getModelData() {
        return ModelData.builder().with(FurnitureBlockEntity.RENDER_DATA,this.virtualBlockEntity.furnitureRenderData(false)).build();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if(this.level != null && this.level.isClientSide) this.refreshClientModel();
    }

    @Override
    public VirtualBlockEntity virtualBlockEntity() {
        return virtualBlockEntity;
    }

    @Override
    public BehaviorBlockEntity behaviorBlockEntity() {
        return behaviorBlockEntity;
    }

    @Override
    public void sync() {
        syncAppearance();
    }

    @Override
    public void onChunkUnloaded() {
        behaviorBlockEntity.handle();
        virtualBlockEntity.handle();
        super.onChunkUnloaded();
    }

    public void dropInstallMaterial() {
        if(this.level == null || this.level.isClientSide) return;
        behaviorBlockEntity.remove();
        for(Map.Entry<String,MaterialState> entry : furnitureApperance.installMaterial().entrySet()) {
            List<ItemStack> itemStackList=virtualBlockEntity.dropItems(entry.getKey(),entry.getValue(),!isRemove);
            virtualBlockEntity.remove(entry.getKey());
            dropItems(itemStackList);
        }
        for(VirtualBlock virtualBlock : virtualBlockEntity.virtualBlockCollection()) {
            List<ItemStack> itemStackList=virtualBlockEntity.dropItems(virtualBlock.string(),virtualBlock.materialState(),!isRemove);
            virtualBlockEntity.remove(virtualBlock.string());
            dropItems(itemStackList);
        }
        this.furnitureApperance.clearInstallMaterial();
        this.setChanged();
    }

    private FurnitureDefintion resolve(BlockState blockState) {
        if(blockState.getBlock() instanceof FurnitureDefintionProvider furnitureDefintionProvider) return FurnitureRegistry.get(furnitureDefintionProvider.getFurnitureDefintionId());
        throw new IllegalStateException("Modular stove does not provide furniture");
    }

    private void loadFurnitureData(CompoundTag compoundTag) {
        if(!compoundTag.contains("Furniture",Tag.TAG_COMPOUND)) return;
        this.furnitureApperance.load(compoundTag.getCompound("Furniture"),this.resolve(this.getBlockState()));
    }

    private void syncAppearance() {
        this.setChanged();
        if(this.level == null) return;
        BlockState blockState=this.getBlockState();
        if(this.level.isClientSide) {
            this.refreshClientModel();
            return;
        }
        this.level.sendBlockUpdated(this.worldPosition,blockState,blockState, Block.UPDATE_CLIENTS);
    }

    private void refreshClientModel() {
        this.requestModelDataUpdate();
        if(this.level == null || !this.level.isClientSide) return;
        BlockState blockState=this.getBlockState();
        this.level.sendBlockUpdated(this.worldPosition,blockState,blockState,Block.UPDATE_ALL);
    }

    public void setRemove(boolean value) {
        isRemove=value;
    }

    public void tick() {
        behaviorBlockEntity.set();
        virtualBlockEntity.tick();
        behaviorBlockEntity.tick();
        virtualBlockEntity.sync();
    }

    private void dropItems(List<ItemStack> itemStackList) {
        if(level == null || level.isClientSide) return;
        for(ItemStack itemStack : itemStackList) {
            if(!itemStack.isEmpty()) Containers.dropItemStack(level,worldPosition.getX() + 0.5,worldPosition.getY() + 0.5,worldPosition.getZ() + 0.5,itemStack);
        }
    }
}
