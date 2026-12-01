package net.chaolux.vanilladelight.api.furniture.virtual;

import com.mojang.logging.LogUtils;
import net.chaolux.vanilladelight.common.block.entity.FurnitureBlockEntity;
import net.chaolux.vanilladelight.common.furniture.MaterialState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.function.Supplier;

public class VirtualBlock {
    private static final Logger LOGGER= LogUtils.getLogger();
    private final FurnitureBlockEntity furnitureBlockEntity;
    private final String string;
    private final MaterialState materialState;
    private BlockState blockState;
    private BlockEntity blockEntity;
    private CompoundTag compoundTag;
    private boolean value;
    private boolean menu;
    private boolean current;
    private boolean fail;
    private boolean syncValue;
    public VirtualBlock(FurnitureBlockEntity furnitureBlockEntity,String string,MaterialState materialState) {
        this.furnitureBlockEntity=furnitureBlockEntity;
        this.string=string;
        this.materialState=materialState;
        this.blockState=state(materialState.state());
    }

    private static BlockState state(BlockState blockState) {
        if(blockState.hasProperty(BlockStateProperties.CHEST_TYPE)) blockState=blockState.setValue(BlockStateProperties.CHEST_TYPE, ChestType.SINGLE);
        if(blockState.hasProperty(BlockStateProperties.WATERLOGGED)) blockState=blockState.setValue(BlockStateProperties.WATERLOGGED,false);
        if(blockState.hasProperty(BlockStateProperties.OPEN)) blockState=blockState.setValue(BlockStateProperties.OPEN,false);
        if(blockState.hasProperty(BlockStateProperties.LIT)) blockState=blockState.setValue(BlockStateProperties.LIT,false);
        return blockState;
    }

    public FurnitureBlockEntity furnitureBlockEntity() {
        return furnitureBlockEntity;
    }

    public String string() {
        return string;
    }

    public MaterialState materialState() {
        return materialState;
    }

    @Nullable
    public Level level() {
        return furnitureBlockEntity.getLevel();
    }

    public BlockPos blockPos() {
        return furnitureBlockEntity.getBlockPos();
    }

    public BlockState blockState() {
        return blockState;
    }

    @Nullable
    public BlockEntity blockEntity() {
        return blockEntity;
    }

    public boolean isValue() {
        return value;
    }

    public boolean isFail() {
        return fail;
    }

    public boolean isCurrent() {
        return current;
    }

    public boolean isMenu() {
        return menu;
    }

    public boolean isChest() {
        return blockEntity != null || compoundTag != null;
    }

    public <T> T setVirtualBlockThreadLocal(Supplier<T> supplier) {
        return VirtualBlockBuilder.setVirtualBlockThreadLocal(this,supplier);
    }

    public void getVirtualBlockThreadLocal(Runnable runnable) {
        VirtualBlockBuilder.setVirtualBlockThreadLocal(this,runnable);
    }

    public void setCurrent(boolean data) {
        if(current != data) {
            current=data;
            syncValue=true;
        }
    }

    public boolean setState(BlockState state) {
        if(state.getBlock() != blockState.getBlock()) return false;
        if(state.hasProperty(BlockStateProperties.CHEST_TYPE)) state=state.setValue(BlockStateProperties.CHEST_TYPE,ChestType.SINGLE);
        if(state.hasProperty(BlockStateProperties.WATERLOGGED)) state=state.setValue(BlockStateProperties.WATERLOGGED,false);
        if(state == blockState) return true;
        blockState=state;
        if(blockEntity != null) blockEntity.setBlockState(state);
        setChanged(true);
        return true;
    }

    public void setChanged(boolean data) {
        if(data) syncValue=true;
        if(level() != null && !level().isClientSide) VirtualBlockBuilder.getVirtualBlockThreadLocal(furnitureBlockEntity::setChanged);
    }

    public boolean setSyncValue() {
        boolean data=syncValue;
        syncValue=false;
        return data;
    }

    private void setBlockEntity() {
        if(blockEntity != null || !(blockState.getBlock() instanceof EntityBlock entityBlock) || level() == null) return;
        BlockEntity block=entityBlock.newBlockEntity(blockPos(),blockState);
        if(block == null) return;
        if(block.onlyOpCanSetNbt()) {
            if(compoundTag != null) throw new IllegalStateException("Fail virtual block type");
            return;
        }
        if(!block.getType().isValid(blockState)) throw new IllegalStateException("Invalid virtual block type");
        blockEntity=block;
        try {
            block.setLevel(level());
            if(compoundTag != null) {
                CompoundTag tag=compoundTag.copy();
                String strings= BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(block.getType()).toString();
                if(!strings.equals(tag.getString("id"))) throw new IllegalStateException("Virtual block type change " + strings);
                tag.putInt("x",blockPos().getX());
                tag.putInt("y",blockPos().getY());
                tag.putInt("z",blockPos().getZ());
                block.load(tag);
            }
        } catch (Throwable throwable) {
            blockEntity=null;
            throw throwable;
        }
    }

    @Nullable
    public MenuProvider menuProvider() {
        if(level() == null) return null;
        return setVirtualBlockThreadLocal(() -> {
            MenuProvider menuProvider=blockState.getMenuProvider(level(),blockPos());
            return menuProvider != null ? menuProvider : blockEntity instanceof MenuProvider provider ? provider : null;
        });
    }

    public boolean menu() {
        if(value) return menu;
        if(fail || level() == null) return false;
        if(!BuiltInRegistries.BLOCK.containsKey(materialState.resourceLocation())) return false;
        try {
            getVirtualBlockThreadLocal(this::setBlockEntity);
            menu=menuProvider() != null;
            if(menu && blockEntity != null) {
                getVirtualBlockThreadLocal(blockEntity::onLoad);
            } else if(!menu && blockEntity != null) {
                blockEntity.setRemoved();
                blockEntity=null;
            }
            value=true;
            return menu;
        } catch (Throwable throwable) {
            fail(throwable);
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    public void tick() {
        if(!current || fail || blockEntity == null || level() == null || level().isClientSide) return;
        try {
            getVirtualBlockThreadLocal(() -> {
                if(blockState.getBlock() instanceof EntityBlock entityBlock) {
                    BlockEntityTicker blockEntityTicker=entityBlock.getTicker(level(),blockState,blockEntity.getType());
                    if(blockEntityTicker != null) blockEntityTicker.tick(level(),blockPos(),blockState,blockEntity);
                }
            });
            if(level().getGameTime() % 20 == 0) setChanged(false);
        } catch (Throwable throwable) {
            fail(throwable);
        }
    }

    public void fail(Throwable throwable) {
        if(!fail) LOGGER.error("Fail virtual block {} at {} section {}",materialState.resourceLocation(),blockPos(),string,throwable);
        fail=true;
        setCurrent(false);
        setChanged(true);
    }

    @Nullable
    public CompoundTag getCompoundTag() {
        if(blockEntity != null) {
            CompoundTag tag=setVirtualBlockThreadLocal(blockEntity::saveWithFullMetadata);
            compoundTag=tag.copy();
        }
        return compoundTag == null ? null : compoundTag.copy();
    }

    public CompoundTag save() {
        CompoundTag tag=new CompoundTag();
        tag.put("VirtualMaterialState",materialState.save());
        tag.put("VirtualBlockState",MaterialState.from(blockState).save());
        tag.putBoolean("Fail",fail);
        CompoundTag tags=getCompoundTag();
        if(tags != null) tag.put("VirtualEntity",tags);
        return tag;
    }

    public static VirtualBlock load(FurnitureBlockEntity furnitureBlockEntity,String string,CompoundTag tag) {
        VirtualBlock virtualBlock=new VirtualBlock(furnitureBlockEntity,string,MaterialState.load(tag.getCompound("VirtualMaterialState")));
        MaterialState state=MaterialState.load(tag.getCompound("VirtualBlockState"));
        if(state.resourceLocation().equals(virtualBlock.materialState.resourceLocation())) virtualBlock.blockState=state.state();
        if(tag.contains("VirtualEntity", Tag.TAG_COMPOUND)) virtualBlock.compoundTag=tag.getCompound("VirtualEntity").copy();
        virtualBlock.fail=tag.getBoolean("Fail");
        return virtualBlock;
    }

    public CompoundTag saveClient() {
        CompoundTag tag=new CompoundTag();
        tag.put("VirtualMaterialState",materialState.save());
        tag.put("VirtualBlockState",MaterialState.from(blockState).save());
        return tag;
    }

    public void loadClient(CompoundTag compoundTag) {
        BlockState state=MaterialState.load(compoundTag.getCompound("VirtualBlockState")).state();
        if(state.getBlock() == blockState.getBlock()) setState(state);
        setCurrent(true);
    }

    public boolean setClientBlockEntity() {
        if(fail || !current || level() == null || !level().isClientSide) return false;
        try {
            getVirtualBlockThreadLocal(this::setBlockEntity);
            return !(blockState.getBlock() instanceof EntityBlock) || blockEntity != null;
        } catch (Throwable throwable) {
            fail(throwable);
            return false;
        }
    }

    public void clear() {
        setCurrent(false);
        if(blockEntity != null) {
            getVirtualBlockThreadLocal(blockEntity::setRemoved);
            blockEntity=null;
        }
    }

    public void handle() {
        if(blockEntity != null) {
            try {
                getVirtualBlockThreadLocal(blockEntity::onChunkUnloaded);
            } catch (Throwable throwable) {
                fail(throwable);
            }
        }
    }
}
