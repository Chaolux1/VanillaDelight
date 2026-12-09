package net.chaolux.vanilladelight.api.furniture.behavior;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.chaolux.vanilladelight.api.furniture.FurnitureMaterial;
import net.chaolux.vanilladelight.api.furniture.virtual.VirtualBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;
import org.jetbrains.annotations.NotNull;
import vectorwing.farmersdelight.common.block.entity.AbstractStoveBlockEntity;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

public class BehaviorInteractions {
    public static synchronized void register() {
        interaction("transfer_item",BehaviorInteractions::transferItem);
        interaction("modify_data",BehaviorInteractions::modifyData);
        interaction("conditional",BehaviorInteractions::conditional);
        interaction("selector",BehaviorInteractions::selector);
        interaction("open_menu",BehaviorInteractions::openMenu);
        interaction("set_sound",BehaviorInteractions::setSound);
        interaction("set_message",BehaviorInteractions::setMessage);
        interaction("set_recipe",BehaviorInteractions::setRecipe);
        interaction("set_compost",BehaviorInteractions::setCompost);
        interaction("get_honey_level",BehaviorInteractions::getHoneyLevel);
        interaction("get_honey",BehaviorInteractions::getHoney);
        interaction("set_cooking_slot",BehaviorInteractions::setCookingSlot);
        interaction("set_block_property",BehaviorInteractions::setBlockProperty);
        interaction("bait_mob",BehaviorInteractions::baitMob);
        condition("inventory_fill",BehaviorInteractions::inventoryFill);
        condition("inventory_contain",BehaviorInteractions::inventoryItem);
        condition("nearby_block",BehaviorInteractions::nearbyBlock);
        condition("block_property",BehaviorInteractions::blockProperty);
        condition("data",BehaviorInteractions::data);
        condition("handheld",BehaviorInteractions::handheld);
        condition("interaction",BehaviorInteractions::interaction);
        condition("random_chance",BehaviorInteractions::randomChance);
        condition("redstone",jsonObject -> (behaviorBuilder,interaction) -> level(behaviorBuilder).hasNeighborSignal(blockPos(behaviorBuilder)));
        condition("all",jsonObject -> {
            List<BehaviorCondition> behaviorConditionList=JsonModularBehavior.behaviorConditions(jsonObject.get("conditions"));
            return (behaviorBuilder,interaction) -> matches(behaviorConditionList,behaviorBuilder,interaction);
        });
        condition("any",jsonObject -> {
            List<BehaviorCondition> behaviorConditionList=JsonModularBehavior.behaviorConditions(jsonObject.get("conditions"));
            return (behaviorBuilder,interaction) -> behaviorConditionList.stream().anyMatch(behaviorCondition -> behaviorCondition.value(behaviorBuilder,interaction));
        });
        condition("not",jsonObject -> {
            BehaviorCondition behaviorCondition=VirtualBehaviorDataRegistry.behaviorCondition(GsonHelper.getAsJsonObject(jsonObject,"condition"));
            return (behaviorBuilder,interaction) -> !behaviorCondition.value(behaviorBuilder,interaction);
        });
    }

    private static void interaction(String string, Function<JsonObject,BehaviorInteraction> jsonObjectBehaviorInteractionFunction) {
        VirtualBehaviorDataRegistry.registerInteraction(new ResourceLocation("vanilladelight",string),jsonObjectBehaviorInteractionFunction);
    }

    private static void condition(String string, Function<JsonObject,BehaviorCondition> jsonObjectBehaviorConditionFunction) {
        VirtualBehaviorDataRegistry.registerCondition(new ResourceLocation("vanilladelight",string),jsonObjectBehaviorConditionFunction);
    }

    private static InteractionResult interactionResult(boolean value) {
        return value ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    public static InteractionResult use(List<BehaviorInteraction> behaviorInteractionList,BehaviorBuilder behaviorBuilder,BehaviorInteraction.Interaction interaction) {
        boolean value=false;
        for(BehaviorInteraction behaviorInteraction : behaviorInteractionList) {
            InteractionResult interactionResult=behaviorInteraction.use(behaviorBuilder,interaction);
            if(interactionResult == InteractionResult.FAIL || interactionResult == InteractionResult.CONSUME || interactionResult == InteractionResult.CONSUME_PARTIAL) return interactionResult;
            value |= interactionResult == InteractionResult.SUCCESS;
        }
        return interactionResult(value);
    }

    private static boolean matches(List<BehaviorCondition> behaviorConditionList,BehaviorBuilder behaviorBuilder,BehaviorInteraction.Interaction interaction) {
        return behaviorConditionList.stream().allMatch(behaviorCondition -> behaviorCondition.value(behaviorBuilder,interaction));
    }

    private static BehaviorInteraction transferItem(JsonObject jsonObject) {
        String from=current(jsonObject,"from",true);
        String to=current(jsonObject,"to",false);
        if(from.equals(to) || from.startsWith("player.") && to.startsWith("player.") || from.startsWith("nearby.") && to.startsWith("nearby.") || from.equals("level.item") && to.equals("level.drop")) throw new IllegalArgumentException("Invalid transfer item");
        int value=delay(jsonObject,"value",1,1,64);
        Direction fromDirection=side(jsonObject,"from_direction");
        Direction toDirection=side(jsonObject,"to_direction");
        String dropDirection=GsonHelper.getAsString(jsonObject,"direction","front");
        int[] fromSlot=slot(jsonObject,"from_slot");
        int[] toSlot=slot(jsonObject,"to_slot");
        validDirection(dropDirection);
        BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate=behaviorBuilderItemStackBiPredicate(jsonObject);
        return (behaviorBuilder, interaction) -> {
            IItemHandler iItemHandler=inventory(behaviorBuilder,interaction,to,toDirection,toSlot);
            if(from.equals("level.item")) return interactionResult(get(behaviorBuilder,iItemHandler,value,behaviorBuilderItemStackBiPredicate) > 0);
            IItemHandler itemHandler=inventory(behaviorBuilder,interaction,from,fromDirection,fromSlot);
            if(to.equals("level.drop")) return interactionResult(set(behaviorBuilder,itemHandler,value,behaviorBuilderItemStackBiPredicate,direction(behaviorBuilder,dropDirection)) > 0);
            return interactionResult(transfer(behaviorBuilder,itemHandler,iItemHandler,value,behaviorBuilderItemStackBiPredicate) > 0);
        };
    }

    private static BehaviorInteraction modifyData(JsonObject jsonObject) {
        String name=string(jsonObject,"name");
        String operation=string(jsonObject,"operation");
        if(!Set.of("set","add","remove","reset").contains(operation)) throw new IllegalArgumentException("Invalid operation");
        int value=operation.equals("reset") ? 0 : GsonHelper.getAsInt(jsonObject,"value");
        return (behaviorBuilder, interaction) -> {
            CompoundTag compoundTag=behaviorBuilder.compoundTag();
            if(operation.equals("reset")) {
                if(!compoundTag.contains(name)) return InteractionResult.PASS;
                compoundTag.remove(name);
            } else {
                long data=switch (operation) {
                    case "add" -> (long)compoundTag.getInt(name) + value;
                    case "remove" -> (long)compoundTag.getInt(name) - value;
                    default -> value;
                };
                int index=(int)Math.max(Integer.MIN_VALUE,Math.min(Integer.MAX_VALUE,data));
                if(compoundTag.contains(name) && compoundTag.getInt(name) == index) return InteractionResult.PASS;
                compoundTag.putInt(name,index);
            }
            behaviorBuilder.set();
            return InteractionResult.SUCCESS;
        };
    }

    private static BehaviorInteraction conditional(JsonObject jsonObject) {
        List<BehaviorCondition> conditions=JsonModularBehavior.behaviorConditions(jsonObject.get("conditions"));
        List<BehaviorInteraction> interactions=JsonModularBehavior.behaviorInteraction(jsonObject.get("interactions"));
        List<BehaviorInteraction> elses=JsonModularBehavior.behaviorInteraction(jsonObject.get("else"));
        return (behaviorBuilder, interaction) -> use(matches(conditions,behaviorBuilder,interaction) ? interactions : elses,behaviorBuilder,interaction);
    }

    private static BehaviorInteraction selector(JsonObject jsonObject) {
        List<BehaviorInteraction> interactions=JsonModularBehavior.behaviorInteraction(jsonObject.get("interactions"));
        List<BehaviorInteraction> success=JsonModularBehavior.behaviorInteraction(jsonObject.get("success"));
        List<BehaviorInteraction> fail=JsonModularBehavior.behaviorInteraction(jsonObject.get("fail"));
        return (behaviorBuilder, interaction) -> {
            for(BehaviorInteraction behaviorInteraction : interactions) {
                InteractionResult interactionResult=behaviorInteraction.use(behaviorBuilder,interaction);
                if(interactionResult == InteractionResult.SUCCESS) {
                    InteractionResult result=use(success,behaviorBuilder,interaction);
                    return result == InteractionResult.PASS ? interactionResult : result;
                }
                if(interactionResult != InteractionResult.PASS) return interactionResult;
            }
            InteractionResult interactionResult=use(fail,behaviorBuilder,interaction);
            return interactionResult == InteractionResult.SUCCESS ? InteractionResult.PASS : interactionResult;
        };
    }

    private static BehaviorInteraction openMenu(JsonObject jsonObject) {
        String target=string(jsonObject,"target");
        return (behaviorBuilder, interaction) -> {
            if(interaction == null) return InteractionResult.PASS;
            InteractionResult interactionResult=behaviorBuilder.use(target,interaction.player(),interaction.interactionHand(),interaction.blockHitResult());
            return interactionResult == InteractionResult.SUCCESS ? InteractionResult.CONSUME : interactionResult;
        };
    }

    private static BehaviorInteraction setRecipe(JsonObject jsonObject) {
        String from=current(jsonObject,"from",true);
        String to=current(jsonObject,"to",false);
        String name=string(jsonObject,"name");
        ResourceLocation resourceLocation=new ResourceLocation(string(jsonObject,"recipe"));
        return (behaviorBuilder, interaction) -> {
            VirtualBlock virtualBlock=behaviorBuilder.virtualBlock(name);
            if(virtualBlock == null) return InteractionResult.PASS;
            Recipe<?> recipe=level(behaviorBuilder).getRecipeManager().byKey(resourceLocation).orElse(null);
            if(!(recipe instanceof SingleItemRecipe singleItemRecipe)) return InteractionResult.PASS;
            IItemHandler iItemHandler=inventory(behaviorBuilder,interaction,from,null,null);
            IItemHandler itemHandler=inventory(behaviorBuilder,interaction,to,null,null);
            if(iItemHandler == null || itemHandler == null) return InteractionResult.PASS;
            int value=slots(behaviorBuilder,iItemHandler,(builder, itemStack) -> singleItemRecipe.matches(new SimpleContainer(itemStack),level(builder)) && !itemStack.hasCraftingRemainingItem());
            if(value < 0) return InteractionResult.PASS;
            ItemStack itemStack=iItemHandler.extractItem(value,1,true);
            ItemStack stack=singleItemRecipe.assemble(new SimpleContainer(itemStack),level(behaviorBuilder).registryAccess());
            if(stack.isEmpty() || !stack.isItemEnabled(level(behaviorBuilder).enabledFeatures()) || !ItemHandlerHelper.insertItemStacked(itemHandler,stack.copy(),true).isEmpty()) return InteractionResult.PASS;
            ItemStack itemStacks=iItemHandler.extractItem(value,1,false);
            if(itemStacks.isEmpty()) return InteractionResult.PASS;
            if(!ItemStack.isSameItemSameTags(itemStack,itemStacks)) {
                remove(behaviorBuilder,iItemHandler,value,itemStacks);
                return InteractionResult.PASS;
            }
            drop(behaviorBuilder,ItemHandlerHelper.insertItemStacked(itemHandler,stack,false));
            behaviorBuilder.set();
            return InteractionResult.SUCCESS;
        };
    }

    private static BehaviorInteraction setCompost(JsonObject jsonObject) {
        String from = current(jsonObject, "from", true);
        String to = current(jsonObject, "to", false);
        String name = string(jsonObject, "name");
        BiPredicate<BehaviorBuilder, ItemStack> behaviorBuilderItemStackBiPredicate = behaviorBuilderItemStackBiPredicate(jsonObject);
        return (behaviorBuilder, interaction) -> {
            VirtualBlock virtualBlock = behaviorBuilder.virtualBlock(name);
            if (virtualBlock == null) return InteractionResult.PASS;
            BlockState blockState = virtualBlock.blockState();
            if(!blockState.hasProperty(BlockStateProperties.LEVEL_COMPOSTER)) return InteractionResult.PASS;
            int value = blockState.getValue(BlockStateProperties.LEVEL_COMPOSTER);
            IItemHandler iItemHandler = inventory(behaviorBuilder, interaction, from, null, null);
            IItemHandler itemHandler = inventory(behaviorBuilder, interaction, to, null, null);
            String string = "compost_level" + name;
            CompoundTag compoundTag = behaviorBuilder.compoundTag();
            if (value == 7) {
                long data = level(behaviorBuilder).getGameTime();
                if (!compoundTag.contains(string)) {
                    compoundTag.putLong(string, data + 20);
                    behaviorBuilder.set();
                    return InteractionResult.PASS;
                }
                if (data < compoundTag.getLong(string)) return InteractionResult.PASS;
                compoundTag.remove(string);
                behaviorBuilder.set();
                return interactionResult(virtualBlock.setState(blockState.setValue(BlockStateProperties.LEVEL_COMPOSTER, 8)));
            }
            if(compoundTag.contains(string)) {
                compoundTag.remove(string);
                behaviorBuilder.set();
            }
            if(value == 8) {
                ItemStack itemStack=new ItemStack(Items.BONE_MEAL);
                if(itemHandler == null || !ItemHandlerHelper.insertItemStacked(itemHandler,itemStack.copy(),true).isEmpty()) return InteractionResult.PASS;
                if(!virtualBlock.setState(blockState.setValue(BlockStateProperties.LEVEL_COMPOSTER,0))) return InteractionResult.PASS;
                drop(behaviorBuilder,ItemHandlerHelper.insertItemStacked(itemHandler,itemStack,false));
                behaviorBuilder.set();
                return InteractionResult.SUCCESS;
            }
            int data=slots(behaviorBuilder,iItemHandler,(builder, itemStack) -> behaviorBuilderItemStackBiPredicate.test(builder,itemStack) && ComposterBlock.COMPOSTABLES.getFloat(itemStack.getItem()) > 0);
            if(data < 0) return InteractionResult.PASS;
            ItemStack itemStack=iItemHandler.extractItem(data,1,false);
            if(itemStack.isEmpty()) return InteractionResult.PASS;
            float index=ComposterBlock.COMPOSTABLES.getFloat(itemStack.getItem());
            boolean values=value == 0 || level(behaviorBuilder).random.nextFloat() < index;
            if(values && !virtualBlock.setState(blockState.setValue(BlockStateProperties.LEVEL_COMPOSTER,value + 1))) {
                remove(behaviorBuilder,iItemHandler,data,itemStack);
                return InteractionResult.PASS;
            }
            if(values && value == 6) compoundTag.putLong(string,level(behaviorBuilder).getGameTime() + 20);
            behaviorBuilder.set();
            return InteractionResult.SUCCESS;
        };
    }

    private static BehaviorInteraction getHoneyLevel(JsonObject jsonObject) {
        String name=string(jsonObject,"name");
        int radius=delay(jsonObject,"radius",2,1,4);
        return (behaviorBuilder, interaction) -> {
            VirtualBlock virtualBlock=behaviorBuilder.virtualBlock(name);
            if(!isBee(virtualBlock)) return InteractionResult.PASS;
            BlockState blockState=virtualBlock.blockState();
            int value=blockState.getValue(BlockStateProperties.LEVEL_HONEY);
            if(value >= 5) return InteractionResult.PASS;
            List<Bee> beeList=level(behaviorBuilder).getEntitiesOfClass(Bee.class,new AABB(blockPos(behaviorBuilder)).inflate(radius),BehaviorInteractions::isNectar);
            if(beeList.isEmpty() || !virtualBlock.setState(blockState.setValue(BlockStateProperties.LEVEL_HONEY,value + 1))) return InteractionResult.PASS;
            beeList.get(0).dropOffNectar();
            behaviorBuilder.set();
            return InteractionResult.SUCCESS;
        };
    }

    private static BehaviorInteraction getHoney(JsonObject jsonObject) {
        String from = current(jsonObject, "from", true);
        String to = current(jsonObject, "to", false);
        String name = string(jsonObject, "name");
        String mode=string(jsonObject,"mode");
        if(!Set.of("glass_bottle","shears").contains(mode)) throw new IllegalArgumentException("Invalid mode");
        boolean glassBottle=mode.equals("glass_bottle");
        return (behaviorBuilder, interaction) -> {
            VirtualBlock virtualBlock=behaviorBuilder.virtualBlock(name);
            if(!isBee(virtualBlock) || virtualBlock.blockState().getValue(BlockStateProperties.LEVEL_HONEY) != 5) return InteractionResult.PASS;
            IItemHandler iItemHandler=inventory(behaviorBuilder,interaction,from,null,null);
            IItemHandler itemHandler=inventory(behaviorBuilder,interaction,to,null,null);
            if(iItemHandler == null || itemHandler == null) return InteractionResult.PASS;
            int value=slots(behaviorBuilder,iItemHandler,(builder, itemStack) -> itemStack.is(glassBottle ? Items.GLASS_BOTTLE : Items.SHEARS));
            if(value < 0) return InteractionResult.PASS;
            ItemStack itemStack=new ItemStack(glassBottle ? Items.HONEY_BOTTLE : Items.HONEYCOMB,glassBottle ? 1 : 3);
            if(!glassBottle && !ItemHandlerHelper.insertItemStacked(itemHandler,itemStack.copy(),true).isEmpty()) return InteractionResult.PASS;
            ItemStack stack=iItemHandler.extractItem(value,1,false);
            if(stack.isEmpty()) return InteractionResult.PASS;
            if(!ItemHandlerHelper.insertItemStacked(itemHandler,itemStack.copy(),true).isEmpty() || !virtualBlock.setState(virtualBlock.blockState().setValue(BlockStateProperties.LEVEL_HONEY,0))) {
                remove(behaviorBuilder,iItemHandler,value,stack);
                return InteractionResult.PASS;
            }
            if(!glassBottle) {
                if(stack.hurt(1,level(behaviorBuilder).random,null)) stack.shrink(1);
                remove(behaviorBuilder,iItemHandler,value,stack);
            }
            drop(behaviorBuilder,ItemHandlerHelper.insertItemStacked(itemHandler,itemStack,false));
            behaviorBuilder.set();
            return InteractionResult.SUCCESS;
        };
    }

    private static BehaviorInteraction setSound(JsonObject jsonObject) {
        ResourceLocation resourceLocation=new ResourceLocation(string(jsonObject,"sound"));
        float volume=GsonHelper.getAsFloat(jsonObject,"volume",1);
        float pitch=GsonHelper.getAsFloat(jsonObject,"pitch",1);
        if(!Float.isFinite(volume) || !Float.isFinite(pitch) || volume < 0 || volume > 4 || pitch < 0.1f || pitch > 2) throw new IllegalArgumentException("Invalid sound");
        return (behaviorBuilder, interaction) -> {
            SoundEvent soundEvent= BuiltInRegistries.SOUND_EVENT.getOptional(resourceLocation).orElse(null);
            if(soundEvent == null) return InteractionResult.PASS;
            level(behaviorBuilder).playSound(null,blockPos(behaviorBuilder),soundEvent, SoundSource.BLOCKS,volume,pitch);
            return InteractionResult.SUCCESS;
        };
    }

    private static BehaviorInteraction setMessage(JsonObject jsonObject) {
        String message=string(jsonObject,"message");
        return (behaviorBuilder, interaction) -> {
            if(interaction == null) return InteractionResult.PASS;
            interaction.player().displayClientMessage(Component.literal(message),true);
            return InteractionResult.SUCCESS;
        };
    }

    private static BehaviorInteraction setCookingSlot(JsonObject jsonObject) {
        String from = current(jsonObject, "from", true);
        String name = string(jsonObject, "name");
        int value=delay(jsonObject,"value",1,1,9);
        BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate=behaviorBuilderItemStackBiPredicate(jsonObject);
        return (behaviorBuilder, interaction) -> {
            VirtualBlock virtualBlock=name.equals("registry") ? null : behaviorBuilder.virtualBlock(name);
            if(!name.equals("registry") && virtualBlock == null) return InteractionResult.PASS;
            if((virtualBlock == null ? behaviorBuilder.virtualBehaviorRegistry().setBlockEntity() : virtualBlock.blockEntity()) instanceof AbstractStoveBlockEntity abstractStoveBlockEntity) {
                IItemHandler iItemHandler=inventory(behaviorBuilder,interaction,from,null,null);
                if(iItemHandler == null) return InteractionResult.PASS;
                int data=0;
                for(int index=0;index < iItemHandler.getSlots() && data < value;index++) {
                    while (data < value) {
                        ItemStack itemStack=iItemHandler.extractItem(index,1,true);
                        if(itemStack.isEmpty() || !behaviorBuilderItemStackBiPredicate.test(behaviorBuilder,itemStack)) break;
                        boolean values=virtualBlock == null ? !abstractStoveBlockEntity.shouldDropItems() && !abstractStoveBlockEntity.isFull() : virtualBlock.setVirtualBlockThreadLocal(() -> !abstractStoveBlockEntity.shouldDropItems() && !abstractStoveBlockEntity.isFull());
                        if(!values) return interactionResult(data > 0);
                        Optional<? extends AbstractCookingRecipe> optionalAbstractCookingRecipe=virtualBlock == null ? abstractStoveBlockEntity.getCookingRecipe(itemStack) : virtualBlock.setVirtualBlockThreadLocal(() -> abstractStoveBlockEntity.getCookingRecipe(itemStack));
                        if(optionalAbstractCookingRecipe.isEmpty()) break;
                        ItemStack stack=iItemHandler.extractItem(index,1,false);
                        if(stack.isEmpty()) break;
                        if(!ItemStack.isSameItemSameTags(itemStack,stack)) {
                            remove(behaviorBuilder,iItemHandler,index,stack);
                            break;
                        }
                        int item=stack.getCount();
                        boolean items=virtualBlock == null ? abstractStoveBlockEntity.placeFood(null,stack,optionalAbstractCookingRecipe.get().getCookingTime()) : virtualBlock.setVirtualBlockThreadLocal(() -> abstractStoveBlockEntity.placeFood(null,stack,optionalAbstractCookingRecipe.get().getCookingTime()));
                        if(!stack.isEmpty()) remove(behaviorBuilder,iItemHandler,index,stack);
                        if(!items || item == stack.getCount()) break;
                        data++;
                        behaviorBuilder.set();
                    }
                }
                return interactionResult(data > 0);
            }
            return InteractionResult.PASS;
        };
    }

    private static BehaviorInteraction setBlockProperty(JsonObject jsonObject) {
        String name=string(jsonObject,"name");
        String property=string(jsonObject,"property");
        String value=string(jsonObject,"value");
        return (behaviorBuilder, interaction) -> {
            VirtualBlock virtualBlock=behaviorBuilder.virtualBlock(name);
            if(virtualBlock == null) return InteractionResult.PASS;
            BlockState blockState=virtualBlock.blockState();
            Property<?> propertys=blockState.getBlock().getStateDefinition().getProperty(property);
            return propertys == null ? InteractionResult.PASS : interactionResult(setProperty(virtualBlock,blockState,propertys,value));
        };
    }

    private static BehaviorInteraction baitMob(JsonObject jsonObject) {
        Predicate<Mob> mobPredicate=mobPredicate(jsonObject);
        int radius=delay(jsonObject,"radius",16,1,32);
        int limit=delay(jsonObject,"limit",4,1,16);
        int duration=delay(jsonObject,"duration",40,10,200);
        double speed=GsonHelper.getAsDouble(jsonObject,"speed",1);
        double distance=GsonHelper.getAsDouble(jsonObject,"distance",1.5);
        String direction=GsonHelper.getAsString(jsonObject,"direction","front");
        JsonObject bait=GsonHelper.getAsJsonObject(jsonObject,"bait",new JsonObject());
        String type=GsonHelper.getAsString(bait,"type","none");
        if(!Set.of("none","item","nectar").contains(type)) throw new IllegalArgumentException("Invalid bait");
        String inventory=type.equals("item") ? current(bait,"inventory",true) : "";
        validDirection(direction);
        BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate=behaviorBuilderItemStackBiPredicate(bait);
        return (behaviorBuilder, interaction) -> {
            Level level=level(behaviorBuilder);
            if(level == null || level.isClientSide) return InteractionResult.PASS;
            if(type.equals("item")) {
                IItemHandler iItemHandler=inventory(behaviorBuilder,interaction,inventory,null,null);
                if(slots(behaviorBuilder,iItemHandler,behaviorBuilderItemStackBiPredicate) < 0) return InteractionResult.PASS;
            }
            BlockPos blockPos=blockPos(behaviorBuilder);
            BlockPos pos=blockPos.relative(direction(behaviorBuilder,direction));
            if(!level.hasChunkAt(pos)) return InteractionResult.PASS;
            double x=pos.getX() + 0.5;
            double y=pos.getY() + 0.5;
            double z=pos.getZ() + 0.5;
            List<Mob> mobList=level.getEntitiesOfClass(Mob.class,new AABB(blockPos).inflate(radius),mob -> isBait(mob) && mobPredicate.test(mob) && (!type.equals("nectar") || mob instanceof Bee bee && isNectar(bee)) && mob.distanceToSqr(blockPos.getX() + 0.5,blockPos.getY() + 0.5,blockPos.getZ() + 0.5) <= radius * radius);
            mobList.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(x,y,z)));
            int value=0;
            for(Mob mob : mobList) {
                if(value >= limit) break;
                if(mob.distanceToSqr(x,y,z) <= distance * distance) continue;
                Bait baits=null;
                for(WrappedGoal wrappedGoal : mob.goalSelector.getAvailableGoals()) {
                    if(wrappedGoal.getGoal() instanceof Bait baitValue) {
                        baits=baitValue;
                        break;
                    }
                }
                if(baits == null) {
                    baits=new Bait(mob);
                    mob.goalSelector.addGoal(2,baits);
                }
                if(baits.set(pos,speed,distance,duration,type)) value++;
            }
            return interactionResult(value > 0);
        };
    }

    private static BehaviorCondition inventoryFill(JsonObject jsonObject) {
        String inventory=current(jsonObject,"inventory",true);
        int min=delay(jsonObject,"min",0,0,100);
        int max=delay(jsonObject,"max",100,min,100);
        Direction direction=side(jsonObject,"direction");
        int[] slot=slot(jsonObject,"slot");
        return (behaviorBuilder, interaction) -> {
            double fill=fill(inventory(behaviorBuilder,interaction,inventory,direction,slot));
            return fill >= min && fill <= max;
        };
    }

    private static BehaviorCondition inventoryItem(JsonObject jsonObject) {
        String inventory=current(jsonObject,"inventory",true);
        BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate=behaviorBuilderItemStackBiPredicate(jsonObject);
        Direction direction=side(jsonObject,"direction");
        int[] slot=slot(jsonObject,"slot");
        return (behaviorBuilder, interaction) -> {
            IItemHandler iItemHandler=inventory(behaviorBuilder,interaction,inventory,direction,slot);
            if(iItemHandler == null) return false;
            for(int index=0;index < iItemHandler.getSlots();index++) {
                if(behaviorBuilderItemStackBiPredicate.test(behaviorBuilder,iItemHandler.getStackInSlot(index))) return true;
            }
            return false;
        };
    }

    private static BehaviorCondition nearbyBlock(JsonObject jsonObject) {
        String direction=string(jsonObject,"direction");
        String material=string(jsonObject,"material");
        validDirection(direction);
        if(!FurnitureMaterial.set(material)) throw new IllegalArgumentException("Invalid material");
        return (behaviorBuilder, interaction) -> {
            BlockPos blockPos=blockPos(behaviorBuilder).relative(direction(behaviorBuilder,direction));
            return level(behaviorBuilder).hasChunkAt(blockPos) && FurnitureMaterial.matches(material,level(behaviorBuilder).getBlockState(blockPos));
        };
    }

    private static BehaviorCondition blockProperty(JsonObject jsonObject) {
        String name=string(jsonObject,"name");
        String property=string(jsonObject,"property");
        String value=string(jsonObject,"value");
        return (behaviorBuilder, interaction) -> {
            VirtualBlock virtualBlock=behaviorBuilder.virtualBlock(name);
            BlockState blockState=name.equals("registry") ? behaviorBuilder.virtualBehaviorRegistry().setBlockEntity().getBlockState() : virtualBlock == null ? null : virtualBlock.blockState();
            if(blockState == null) return false;
            Property<?> data=blockState.getBlock().getStateDefinition().getProperty(property);
            return data != null && blockState.hasProperty(data) && data.getValue(value).filter(index -> index.equals(blockState.getValue(data))).isPresent();
        };
    }

    private static BehaviorCondition data(JsonObject jsonObject) {
        String name=string(jsonObject,"name");
        int value=GsonHelper.getAsInt(jsonObject,"value");
        return (behaviorBuilder, interaction) -> behaviorBuilder.compoundTag().getInt(name) == value;
    }

    private static BehaviorCondition handheld(JsonObject jsonObject) {
        BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate=behaviorBuilderItemStackBiPredicate(jsonObject);
        return (behaviorBuilder, interaction) -> interaction != null && behaviorBuilderItemStackBiPredicate.test(behaviorBuilder,interaction.player().getItemInHand(interaction.interactionHand()));
    }

    private static BehaviorCondition interaction(JsonObject jsonObject) {
        String section=string(jsonObject,"section");
        return (behaviorBuilder, interaction) -> interaction != null && section.equals(interaction.string());
    }

    private static BehaviorCondition randomChance(JsonObject jsonObject) {
        float chance=GsonHelper.getAsFloat(jsonObject,"chance");
        return (behaviorBuilder, interaction) -> level(behaviorBuilder).random.nextFloat() < chance;
    }

    private static BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate(JsonObject jsonObject) {
        List<String> stringList=JsonModularBehavior.stringList(jsonObject.get("item"));
        List<Predicate<ItemStack>> predicateList=new ArrayList<>();
        for(String string : stringList) {
            if(string.equals("*")) {
                predicateList.add(itemStack -> true);
            } else if(string.startsWith("#")) {
                TagKey<Item> itemTagKey=TagKey.create(Registries.ITEM,new ResourceLocation(string.substring(1)));
                predicateList.add(itemStack -> itemStack.is(itemTagKey));
            } else {
                ResourceLocation resourceLocation=new ResourceLocation(string);
                predicateList.add(itemStack -> BuiltInRegistries.ITEM.getKey(itemStack.getItem()).equals(resourceLocation));
            }
        }
        String string=GsonHelper.getAsString(jsonObject,"recipe_type","");
        String strings=GsonHelper.getAsString(jsonObject,"resolve","any");
        if(!Set.of("any","block_item","cooking_input","fuel").contains(strings) || Set.of("cooking_input","fuel").contains(strings) && string.isEmpty()) throw new IllegalArgumentException("Invalid cooking recipe");
        ResourceLocation resourceLocation=string.isEmpty() ? null : new ResourceLocation(string);
        return (behaviorBuilder, itemStack) -> {
            if(itemStack.isEmpty() || !predicateList.isEmpty() && predicateList.stream().noneMatch(itemStackPredicate -> itemStackPredicate.test(itemStack))) return false;
            if(strings.equals("any")) return true;
            if(strings.equals("block_item")) return itemStack.getItem() instanceof BlockItem;
            RecipeType<?> recipeType=BuiltInRegistries.RECIPE_TYPE.getOptional(resourceLocation).orElse(null);
            if(recipeType == null) return false;
            if(strings.equals("fuel")) return ForgeHooks.getBurnTime(itemStack,recipeType) > 0;
            Level level=level(behaviorBuilder);
            SimpleContainer simpleContainer=new SimpleContainer(itemStack);
            RecipeType<Recipe<Container>> recipeRecipeType=(RecipeType<Recipe<Container>>)recipeType;
            return level.getRecipeManager().getAllRecipesFor(recipeRecipeType).stream().anyMatch(containerRecipe -> containerRecipe instanceof AbstractCookingRecipe abstractCookingRecipe && abstractCookingRecipe.matches(simpleContainer,level));
        };
    }

    private static Predicate<Mob> mobPredicate(JsonObject jsonObject) {
        List<String> stringList=JsonModularBehavior.stringList(jsonObject.get("mob"));
        if(stringList.isEmpty()) throw new IllegalArgumentException("Invalid mob");
        List<Predicate<Mob>> predicateList=new ArrayList<>();
        for(String string : stringList) {
            if(string.equals("*")) {
                predicateList.add(mob -> true);
            } else if(string.startsWith("#")) {
                TagKey<EntityType<?>> entityTypeTagKey=TagKey.create(Registries.ENTITY_TYPE,new ResourceLocation(string.substring(1)));
                predicateList.add(mob -> mob.getType().is(entityTypeTagKey));
            } else {
                ResourceLocation resourceLocation=new ResourceLocation(string);
                predicateList.add(mob -> BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).equals(resourceLocation));
            }
        }
        return mob -> predicateList.stream().anyMatch(mobPredicate -> mobPredicate.test(mob));
    }

    @Nullable
    public static IItemHandler inventory(BehaviorBuilder behaviorBuilder, @Nullable BehaviorInteraction.Interaction interaction,String string,@Nullable Direction direction,@Nullable int[] value) {
        IItemHandler iItemHandler;
        if(string.equals("main")) {
            if(behaviorBuilder.virtualBehaviorRegistry().setBlockEntity() instanceof AbstractStoveBlockEntity) return null;
            iItemHandler=behaviorBuilder.currentInventory(direction);
        } else if(string.startsWith("nearby.")) {
            iItemHandler=behaviorBuilder.iItemHandler(direction(behaviorBuilder,string.substring("nearby.".length())));
        } else if(string.startsWith("player.")) {
            if(interaction == null) return null;
            iItemHandler=new PlayerMainInvWrapper(interaction.player().getInventory());
            if(string.equals("player.hand")) {
                int data=interaction.player().getInventory().selected;
                iItemHandler=new Slot(iItemHandler,data,data + 1);
            }
        } else if(string.startsWith("level.")) {
            return null;
        } else {
            VirtualBlock virtualBlock=behaviorBuilder.virtualBlock(string);
            if(virtualBlock == null || virtualBlock.blockEntity() instanceof AbstractStoveBlockEntity) return null;
            iItemHandler=behaviorBuilder.inventory(string,direction);
        }
        if(iItemHandler == null || value == null) return iItemHandler;
        if(value[1] >= iItemHandler.getSlots()) return null;
        return new Slot(iItemHandler,value[0],value[1] + 1);
    }

    private static int slots(BehaviorBuilder behaviorBuilder,IItemHandler iItemHandler,BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate) {
        if(iItemHandler == null) return -1;
        for(int index=0;index < iItemHandler.getSlots();index++) {
            ItemStack itemStack=iItemHandler.extractItem(index,1,true);
            if(!itemStack.isEmpty() && behaviorBuilderItemStackBiPredicate.test(behaviorBuilder,itemStack)) return index;
        }
        return -1;
    }

    private static int transfer(BehaviorBuilder behaviorBuilder,IItemHandler iItemHandler,IItemHandler itemHandler,int value,BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate) {
        if(iItemHandler == null || itemHandler == null || iItemHandler == itemHandler) return 0;
        int data=0;
        for(int index=0;index < iItemHandler.getSlots() && data < value;index++) {
            ItemStack itemStack=iItemHandler.extractItem(index,value - data,true);
            if(!itemStack.isEmpty() && behaviorBuilderItemStackBiPredicate.test(behaviorBuilder,itemStack)) data += behaviorBuilder.transferItem(iItemHandler,index,itemHandler,value - data);
        }
        return data;
    }

    private static int get(BehaviorBuilder behaviorBuilder,IItemHandler iItemHandler,int value,BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate) {
        if(iItemHandler == null) return 0;
        BlockPos blockPos=blockPos(behaviorBuilder);
        AABB aabb=new AABB(blockPos.above());
        int data=0;
        for(ItemEntity itemEntity : level(behaviorBuilder).getEntitiesOfClass(ItemEntity.class,aabb,ItemEntity::isAlive)) {
            ItemStack itemStack=itemEntity.getItem();
            if(!behaviorBuilderItemStackBiPredicate.test(behaviorBuilder,itemStack)) continue;
            int index=Math.min(value - data,itemStack.getCount());
            ItemStack stack=itemStack.copy();
            stack.setCount(index);
            ItemStack itemStacks= ItemHandlerHelper.insertItemStacked(iItemHandler,stack,false);
            int values= index - itemStacks.getCount();
            if(values <= 0) continue;
            ItemStack stacks=itemStack.copy();
            stacks.shrink(values);
            if(stacks.isEmpty()) {
                itemEntity.discard();
            } else {
                itemEntity.setItem(stacks);
            }
            data += values;
            behaviorBuilder.set();
            if(data >= value) break;
        }
        return data;
    }

    private static int set(BehaviorBuilder behaviorBuilder,IItemHandler iItemHandler,int value,BiPredicate<BehaviorBuilder,ItemStack> behaviorBuilderItemStackBiPredicate,Direction direction) {
        if(iItemHandler == null) return 0;
        int data=0;
        BlockPos blockPos=blockPos(behaviorBuilder);
        if(!level(behaviorBuilder).hasChunkAt(blockPos.relative(direction))) return 0;
        for (int index=0;index < iItemHandler.getSlots() && data < value;index++) {
            ItemStack itemStack=iItemHandler.extractItem(index,value - data,true);
            if(itemStack.isEmpty() || !behaviorBuilderItemStackBiPredicate.test(behaviorBuilder,itemStack)) continue;
            ItemStack stack=iItemHandler.extractItem(index,value - data,false);
            if(stack.isEmpty()) continue;
            int values=stack.getCount();
            ItemEntity itemEntity=new ItemEntity(level(behaviorBuilder),blockPos.getX() + 0.5 + direction.getStepX() * 0.75,blockPos.getY() + 0.5 + direction.getStepY() * 0.75,blockPos.getZ() + 0.5 + direction.getStepZ() * 0.75,stack);
            itemEntity.setDeltaMovement(direction.getStepX() * 0.2,0.15 + direction.getStepY() * 0.2,direction.getStepZ() * 0.2);
            itemEntity.setDefaultPickUpDelay();
            if(!level(behaviorBuilder).addFreshEntity(itemEntity)) {
                remove(behaviorBuilder,iItemHandler,index,stack);
                break;
            }
            data += values;
            behaviorBuilder.set();
        }
        return data;
    }

    private static void remove(BehaviorBuilder behaviorBuilder,IItemHandler iItemHandler,int value,ItemStack itemStack) {
        if(itemStack.isEmpty()) return;
        ItemStack stack=iItemHandler.insertItem(value,itemStack,false);
        if(!stack.isEmpty()) stack=ItemHandlerHelper.insertItemStacked(iItemHandler,stack,false);
        drop(behaviorBuilder,stack);
        behaviorBuilder.set();
    }

    private static void drop(BehaviorBuilder behaviorBuilder,ItemStack itemStack) {
        if(itemStack.isEmpty()) return;
        BlockPos blockPos=blockPos(behaviorBuilder);
        Containers.dropItemStack(level(behaviorBuilder),blockPos.getX() + 0.5,blockPos.getY() + 1,blockPos.getZ() + 0.5,itemStack);
    }

    private static double fill(IItemHandler iItemHandler) {
        if(iItemHandler == null || iItemHandler.getSlots() == 0) return -1;
        double value=0;
        for(int index=0;index < iItemHandler.getSlots();index++) {
            ItemStack itemStack=iItemHandler.getStackInSlot(index);
            if(!itemStack.isEmpty()) value += Math.min(1,itemStack.getCount() / (double)Math.max(1,Math.min(iItemHandler.getSlotLimit(index),itemStack.getMaxStackSize())));
        }
        return 100 * value / iItemHandler.getSlots();
    }

    private static boolean isBee(VirtualBlock virtualBlock) {
        return virtualBlock != null && virtualBlock.blockState().hasProperty(BlockStateProperties.LEVEL_HONEY);
    }

    private static boolean isBait(Mob mob) {
        return mob.isAlive() && !mob.isNoAi() && !mob.isLeashed() && !mob.isPassenger() && !mob.isVehicle() && mob.getTarget() == null && !(mob instanceof TamableAnimal tamableAnimal && tamableAnimal.isTame());
    }

    private static boolean isNectar(Bee bee) {
        return bee.isAlive() && bee.hasNectar() && !bee.isAngry() && !bee.hasStung() && !bee.hasHive();
    }

    private static <T extends Comparable<T>> boolean setProperty(VirtualBlock virtualBlock,BlockState blockState,Property<T> tProperty,String string) {
        Optional<T> tOptional=tProperty.getValue(string);
        return tOptional.isPresent() && blockState.hasProperty(tProperty) && !blockState.getValue(tProperty).equals(tOptional.get()) && virtualBlock.setState(blockState.setValue(tProperty,tOptional.get()));
    }

    public static int delay(JsonObject jsonObject,String string,int value,int min,int max) {
        int data=GsonHelper.getAsInt(jsonObject,string,value);
        if(data < min || data > max) throw new IllegalArgumentException("Invalid " + string + data);
        return data;
    }

    private static String string(JsonObject jsonObject,String string) {
        return GsonHelper.getAsString(jsonObject,string);
    }

    private static String current(JsonObject jsonObject,String string,boolean value) {
        String strings=string(jsonObject,string);
        if(strings.startsWith("nearby.")) {
            validDirection(strings.substring("nearby.".length()));
        } else if(strings.startsWith("player.") && !Set.of("player.hand","player.inventory").contains(strings)) {
            throw new IllegalArgumentException("Invalid player");
        } else if(strings.startsWith("level.") && !strings.equals(value ? "level.item" : "level.drop")) {
            throw new IllegalArgumentException("Invalid level");
        }
        return strings;
    }

    private static int[] slot(JsonObject jsonObject,String string) {
        if(!jsonObject.has(string)) return null;
        JsonArray jsonArray=GsonHelper.getAsJsonArray(jsonObject,string);
        if(jsonArray.size() != 2) throw new IllegalArgumentException("Invalid slot " + string);
        int value=jsonArray.get(0).getAsInt();
        int data=jsonArray.get(1).getAsInt();
        if(value < 0 || data < value) throw new IllegalArgumentException("Invalid slot " + string);
        return new int[]{value,data};
    }

    private static Direction side(JsonObject jsonObject,String string) {
        String strings=GsonHelper.getAsString(jsonObject,string,"any");
        if(strings.equals("any")) return null;
        Direction direction=Direction.byName(strings);
        if(direction == null) throw new IllegalArgumentException("Invalid side " + strings);
        return direction;
    }

    private static void validDirection(String string) {
        if(!Set.of("front","back","right","left").contains(string) && Direction.byName(string) == null) throw new IllegalArgumentException("Invalid direction " + string);
    }

    private static Direction direction(BehaviorBuilder behaviorBuilder,String string) {
        BlockState blockState=behaviorBuilder.virtualBehaviorRegistry().setBlockEntity().getBlockState();
        Direction direction=blockState.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? blockState.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
        return switch (string) {
            case "front" -> direction;
            case "back" -> direction.getOpposite();
            case "right" -> direction.getClockWise();
            case "left" -> direction.getCounterClockWise();
            default -> Direction.byName(string);
        };
    }

    private record Slot(IItemHandler iItemHandler,int value,int data) implements IItemHandler {
        private int slot(int index) {
            if(index < 0 || index >= getSlots()) throw new IndexOutOfBoundsException(index);
            return value + index;
        }

        public int getSlots() {
            return data - value;
        }

        public @NotNull ItemStack getStackInSlot(int index) {
            return iItemHandler.getStackInSlot(slot(index));
        }

        public @NotNull ItemStack insertItem(int index,ItemStack itemStack,boolean values) {
            return iItemHandler.insertItem(slot(index),itemStack,values);
        }

        public @NotNull ItemStack extractItem(int index,int values,boolean item) {
            return iItemHandler.extractItem(slot(index),values,item);
        }

        public int getSlotLimit(int index) {
            return iItemHandler.getSlotLimit(slot(index));
        }

        public boolean isItemValid(int index,ItemStack itemStack) {
            return iItemHandler.isItemValid(slot(index),itemStack);
        }
    }

    private static class Bait extends Goal {
        private Mob mob;
        private BlockPos blockPos;
        private BlockPos pos;
        private Path path;
        private double speed;
        private double distance;
        private long value;
        private long data;
        private String type="none";
        private Bait(Mob mob) {
            this.mob=mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        public boolean set(BlockPos blockPos,double speed,double distance,int duration,String string) {
            long index=mob.level().getGameTime();
            if(this.blockPos != null && !this.blockPos.equals(blockPos) && index < value && valid()) return false;
            this.blockPos=blockPos.immutable();
            this.speed=speed;
            this.distance=distance;
            this.type=string;
            this.value=index + duration;
            return true;
        }

        @Override
        public boolean canUse() {
            if(!valid() || !distance()) return false;
            long index=mob.level().getGameTime();
            if(index < data) return false;
            data=index + 10;
            path=mob.getNavigation().createPath(blockPos,1);
            return path != null && path.canReach();
        }

        @Override
        public boolean canContinueToUse() {
            return valid() && distance() && Objects.equals(pos,blockPos) && !mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            pos=blockPos;
            if(path != null) mob.getNavigation().moveTo(path,speed);
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
            pos=null;
            path=null;
        }

        private boolean valid() {
            return blockPos != null && mob.level().getGameTime() < value && mob.level().hasChunkAt(blockPos) && isBait(mob) && (!type.equals("nectar") || mob instanceof Bee bee && isNectar(bee));
        }

        private boolean distance() {
            return blockPos != null && mob.distanceToSqr(blockPos.getX() + 0.5,blockPos.getY() + 0.5,blockPos.getZ() + 0.5) > distance * distance;
        }
    }

    private static Level level(BehaviorBuilder behaviorBuilder) {
        return behaviorBuilder.virtualBehaviorRegistry().level();
    }

    private static BlockPos blockPos(BehaviorBuilder behaviorBuilder) {
        return behaviorBuilder.virtualBehaviorRegistry().blockPos();
    }
}

