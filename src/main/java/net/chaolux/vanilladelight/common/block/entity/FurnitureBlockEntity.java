package net.chaolux.vanilladelight.common.block.entity;

import net.chaolux.vanilladelight.api.furniture.FurnitureDefintion;
import net.chaolux.vanilladelight.api.furniture.FurnitureMaterial;
import net.chaolux.vanilladelight.api.furniture.FurnitureRegistry;
import net.chaolux.vanilladelight.api.furniture.behavior.BehaviorBlockEntity;
import net.chaolux.vanilladelight.api.furniture.behavior.VirtualBehaviorRegistry;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlockEntity;
import net.chaolux.vanilladelight.common.block.ModularContainerFurnitureBlock;
import net.chaolux.vanilladelight.common.furniture.*;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

public class FurnitureBlockEntity extends BlockEntity implements VirtualBehaviorRegistry {
    public static final ModelProperty<FurnitureRenderData> RENDER_DATA=new ModelProperty<>();
    private final FurnitureAppearance furnitureAppearance;
    private final VirtualBlockEntity virtualBlockEntity=new VirtualBlockEntity(this);
    private boolean value;
    private final BehaviorBlockEntity behaviorBlockEntity=new BehaviorBlockEntity(this);

    public FurnitureBlockEntity(BlockPos blockPos, BlockState blockState) {
        this(ModBlockEntityTypes.FURNITURE.get(),blockPos,blockState);
    }

    protected FurnitureBlockEntity(BlockEntityType<?> blockEntityType,BlockPos blockPos,BlockState blockState) {
        super(blockEntityType,blockPos,blockState);
        this.furnitureAppearance=new FurnitureAppearance(this.resolveDefinition(blockState));
    }

    public FurnitureAppearance getFurnitureAppearance() {
        return this.furnitureAppearance;
    }

    @Override
    public boolean setMaterial(String string,BlockState blockState) {
        return material(string,blockState,true);
    }

    @Override
    public boolean material(String string,BlockState blockState,boolean value) {
        if(this.furnitureAppearance.isLocked() || !this.furnitureAppearance.definition().defaultMaterialState().containsKey(string) || !FurnitureMaterial.material(this.furnitureAppearance.id(),blockState)) return false;
        MaterialState materialState=this.furnitureAppearance.material(string);
        boolean current=this.furnitureAppearance.isInstallMaterial(string);
        VirtualBlock virtualBlock=this.virtualBlockEntity.get(string);
        List<ItemStack> itemStackList=List.of();
        if(virtualBlock != null && virtualBlock.isChest() && (!current || !virtualBlock.materialState().equals(materialState))) return false;
        if(current && MaterialState.from(blockState).equals(materialState)) return false;
        if(current && this.level != null && !this.level.isClientSide) {
            try {
                itemStackList=this.virtualBlockEntity.dropItems(string,materialState,value);
            } catch (RuntimeException runtimeException) {
                return false;
            }
        }
        if(!this.furnitureAppearance.setMaterial(string,blockState)) return false;
        this.virtualBlockEntity.remove(string);
        if(this.level != null && !this.level.isClientSide) {
            dropItems(itemStackList);
            this.behaviorBlockEntity.set();
            this.virtualBlockEntity.resolve(string);
        }
        this.syncAppearance();
        return true;
    }

    public String cycleStyle() {
        String string=this.furnitureAppearance.cycleStyle();
        this.syncAppearance();
        return string;
    }

    @Override
    public void loadAdditional(CompoundTag compoundTag, HolderLookup.Provider provider) {
        super.loadAdditional(compoundTag,provider);
        if(compoundTag.contains("Furniture", Tag.TAG_COMPOUND)) this.furnitureAppearance.load(compoundTag.getCompound("Furniture"),this.resolveDefinition(this.getBlockState()));
        this.virtualBlockEntity.load(compoundTag.getCompound("VirtualEntity"));
        this.behaviorBlockEntity.load(compoundTag.getCompound("ModularBehavior"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        CompoundTag compoundTag=new CompoundTag();
        compoundTag.put("Furniture",this.furnitureAppearance.save());
        compoundTag.put("VirtualEntity",this.virtualBlockEntity.saveClient());
        return compoundTag;
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag compoundTag,HolderLookup.Provider provider) {
        if(compoundTag.contains("Furniture",Tag.TAG_COMPOUND)) {
            this.furnitureAppearance.load(compoundTag.getCompound("Furniture"),this.resolveDefinition(this.getBlockState()));
            this.virtualBlockEntity.loadClient(compoundTag.getCompound("VirtualEntity"));
            this.refreshClientModel();
        }
    }

    @Override
    public @NotNull ModelData getModelData() {
        boolean open=this.getBlockState().hasProperty(ModularContainerFurnitureBlock.OPEN) && this.getBlockState().getValue(ModularContainerFurnitureBlock.OPEN);
        return ModelData.builder().with(RENDER_DATA,this.virtualBlockEntity.furnitureRenderData(open)).build();
    }

    @Override
    public void onDataPacket(Connection connection,ClientboundBlockEntityDataPacket clientboundBlockEntityDataPacket,HolderLookup.Provider provider) {
        CompoundTag compoundTag=clientboundBlockEntityDataPacket.getTag();
        if(compoundTag != null) this.handleUpdateTag(compoundTag,provider);
    }

    @Override
    public BehaviorBlockEntity behaviorBlockEntity() {
        return behaviorBlockEntity;
    }

    @Override
    public VirtualBlockEntity virtualBlockEntity() {
        return this.virtualBlockEntity;
    }

    @Override
    public void sync() {
        this.syncAppearance();
    }

    @Override
    public void onChunkUnloaded() {
        this.behaviorBlockEntity.handle();
        this.virtualBlockEntity.handle();
        super.onChunkUnloaded();
    }

    public void setValue(boolean data) {
        this.value=data;
    }

    protected FurnitureDefintion resolveDefinition(BlockState blockState) {
        if(blockState.getBlock() instanceof FurnitureDefintionProvider furnitureDefintionProvider) return FurnitureRegistry.get(furnitureDefintionProvider.getFurnitureDefintionId());
        throw new IllegalStateException("Furniture block does not provide id");
    }

    protected void syncAppearance() {
        this.setChanged();
        if(this.level == null) return;
        BlockState blockState=this.getBlockState();
        if(this.level.isClientSide) {
            this.refreshClientModel();
            return;
        }
        this.level.sendBlockUpdated(this.worldPosition,blockState,blockState, Block.UPDATE_CLIENTS);
    }

    public boolean isAppearanceLocked() {
        return this.furnitureAppearance.isLocked();
    }

    public boolean lockAppearance() {
        if(!this.furnitureAppearance.lock()) return false;
        this.syncAppearance();
        return true;
    }

    public boolean unlockAppearance() {
        if(!this.furnitureAppearance.unlock()) return false;
        this.syncAppearance();
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag compoundTag,HolderLookup.Provider provider) {
        super.saveAdditional(compoundTag,provider);
        compoundTag.put("Furniture",this.furnitureAppearance.save());
        compoundTag.put("VirtualEntity",this.virtualBlockEntity.save());
        compoundTag.put("ModularBehavior",this.behaviorBlockEntity.save());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if(this.level != null && this.level.isClientSide) this.refreshClientModel();
    }

    private void refreshClientModel() {
        this.requestModelDataUpdate();
        if(this.level == null || !this.level.isClientSide) return;
        BlockState blockState=this.getBlockState();
        this.level.sendBlockUpdated(this.worldPosition,blockState,blockState, Block.UPDATE_ALL);
    }

    public void dropInstallMaterial() {
        if(this.level == null || this.level.isClientSide) return;
        this.behaviorBlockEntity.remove();
        for(Map.Entry<String,MaterialState> stringMaterialStateEntry : this.furnitureAppearance.installMaterial().entrySet()) {
            List<ItemStack> itemStackList=this.virtualBlockEntity.dropItems(stringMaterialStateEntry.getKey(),stringMaterialStateEntry.getValue(),!this.value);
            this.virtualBlockEntity.remove(stringMaterialStateEntry.getKey());
            dropItems(itemStackList);
        }
        for(VirtualBlock virtualBlock : this.virtualBlockEntity.virtualBlockCollection()) {
            List<ItemStack> itemStackList=this.virtualBlockEntity.dropItems(virtualBlock.string(),virtualBlock.materialState(),!this.value);
            this.virtualBlockEntity.remove(virtualBlock.string());
            dropItems(itemStackList);
        }
        this.furnitureAppearance.clearInstallMaterial();
        this.setChanged();
    }

    public static void tick(Level level, BlockPos blockPos, BlockState blockState, FurnitureBlockEntity furnitureBlockEntity) {
        furnitureBlockEntity.behaviorBlockEntity.set();
        furnitureBlockEntity.virtualBlockEntity.tick();
        furnitureBlockEntity.behaviorBlockEntity.tick();
        furnitureBlockEntity.virtualBlockEntity.sync();
    }

    private void dropItems(List<ItemStack> itemStackList) {
        if(this.level == null || this.level.isClientSide) return;
        for(ItemStack itemStack : itemStackList) {
            if(!itemStack.isEmpty()) Containers.dropItemStack(this.level,this.worldPosition.getX() + 0.5,this.worldPosition.getY() + 0.5,this.worldPosition.getZ() + 0.5,itemStack);
        }
    }
}
