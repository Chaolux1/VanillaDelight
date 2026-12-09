package net.chaolux.vanilladelight.api.furniture.behavior;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.chaolux.vanilladelight.api.furniture.FurnitureMaterial;
import net.chaolux.vanilladelight.common.furniture.MaterialState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.*;

public class JsonModularBehavior implements ModularBehavior {
    private final ResourceLocation resourceLocation;
    private final Set<String> stringSet;
    private final Map<String, List<String>> stringListMap;
    private final Map<String,Boolean> stringBooleanMap;
    private final List<BehaviorInteraction> current;
    private final List<BehaviorInteraction> previous;
    private final List<BehaviorInteraction> tick;
    private final List<BehaviorInteraction> handle;
    private final List<BehaviorInteraction> remove;
    private final List<Interaction> interactionList;
    private final int value;
    private final String string;
    private final List<BehaviorCondition> behaviorConditionList;
    public JsonModularBehavior(JsonObject jsonObject) {
        resourceLocation=ResourceLocation.parse(GsonHelper.getAsString(jsonObject,"furniture"));
        stringSet=Set.copyOf(stringList(jsonObject.get("styles")));
        Map<String,List<String>> listMap=new LinkedHashMap<>();
        GsonHelper.getAsJsonObject(jsonObject,"material",new JsonObject()).entrySet().forEach(stringJsonElementEntry -> {
            List<String> strings=stringList(stringJsonElementEntry.getValue());
            if(strings.isEmpty() || strings.stream().anyMatch(value -> !FurnitureMaterial.set(value))) throw new IllegalArgumentException("Invalid material " + stringJsonElementEntry.getKey());
            listMap.put(stringJsonElementEntry.getKey(),strings);
        });
        stringListMap=Map.copyOf(listMap);
        Map<String,Boolean> booleanMap=new LinkedHashMap<>();
        GsonHelper.getAsJsonObject(jsonObject,"virtual",new JsonObject()).entrySet().forEach(stringJsonElementEntry -> {
            booleanMap.put(stringJsonElementEntry.getKey(),GsonHelper.getAsBoolean(stringJsonElementEntry.getValue().getAsJsonObject(),"ticker",false));
        });
        stringBooleanMap=Map.copyOf(booleanMap);
        current=behaviorInteraction(jsonObject.get("current"));
        previous=behaviorInteraction(jsonObject.get("off"));
        handle=behaviorInteraction(jsonObject.get("handle"));
        remove=behaviorInteraction(jsonObject.get("remove"));
        JsonObject object=GsonHelper.getAsJsonObject(jsonObject,"tick",new JsonObject());
        value=BehaviorInteractions.delay(object,"delay",20,1,72000);
        tick=behaviorInteraction(object.get("interaction"));
        behaviorConditionList=behaviorConditions(jsonObject.get("condition"));
        List<Interaction> interactions=new ArrayList<>();
        JsonElement jsonElement=jsonObject.get("use");
        if(jsonElement != null) {
            if(jsonElement.isJsonArray()) {
                for (JsonElement element : jsonElement.getAsJsonArray()) {
                    interactions.add(new Interaction(element.getAsJsonObject()));
                }
            } else {
                interactions.add(new Interaction(jsonElement.getAsJsonObject()));
            }
        }
        interactionList=List.copyOf(interactions);
        string=jsonObject.has("output") ? GsonHelper.getAsString(jsonObject.getAsJsonObject("output"),"to") : null;
        if(string != null && (string.equals("main") || !stringBooleanMap.containsKey(string))) throw new IllegalArgumentException("Invalid output " + string);
    }

    @Override
    public boolean matches(ResourceLocation location) {
        return resourceLocation.equals(location);
    }

    @Override
    public boolean value(BehaviorBuilder behaviorBuilder) {
        if(!resourceLocation.equals(behaviorBuilder.furnitureAppearance().id()) || !stringSet.isEmpty() && !stringSet.contains(behaviorBuilder.furnitureAppearance().style())) return false;
        for(Map.Entry<String, List<String>> stringListEntry : stringListMap.entrySet()) {
            MaterialState materialState=behaviorBuilder.furnitureAppearance().material(stringListEntry.getKey());
            if(materialState == null || !FurnitureMaterial.functions(materialState.state()) || !FurnitureMaterial.material(resourceLocation,materialState.state()) || stringListEntry.getValue().stream().noneMatch(strings -> behaviorBuilder.matches(stringListEntry.getKey(),strings))) return false;
        }
        return value(behaviorConditionList,behaviorBuilder,null);
    }

    @Override
    public Map<String,Boolean> map(BehaviorBuilder behaviorBuilder) {
        return stringBooleanMap;
    }

    @Override
    public void setCurrent(BehaviorBuilder behaviorBuilder) {
        use(current,behaviorBuilder,null);
    }

    @Override
    public void setPrevious(BehaviorBuilder behaviorBuilder) {
        use(previous,behaviorBuilder,null);
    }

    @Override
    public void handle(BehaviorBuilder behaviorBuilder) {
        use(handle,behaviorBuilder,null);
    }

    @Override
    public void remove(BehaviorBuilder behaviorBuilder) {
        use(remove,behaviorBuilder,null);
    }

    @Override
    public void tick(BehaviorBuilder behaviorBuilder) {
        VirtualBehaviorRegistry virtualBehaviorRegistry=behaviorBuilder.virtualBehaviorRegistry();
        if(Math.floorMod(virtualBehaviorRegistry.level().getGameTime() + virtualBehaviorRegistry.blockPos().asLong(),value) == 0) use(tick,behaviorBuilder,null);
    }

    @Override
    public InteractionResult use(BehaviorBuilder behaviorBuilder, String string, Player player, InteractionHand interactionHand, BlockHitResult blockHitResult) {
        BehaviorInteraction.Interaction interaction =new BehaviorInteraction.Interaction(string,player,interactionHand,blockHitResult);
        for (Interaction interactions : interactionList) {
            if(!interactions.matches(behaviorBuilder,interaction)) continue;
            InteractionResult interactionResult=use(interactions.behaviorInteractionList,behaviorBuilder,interaction);
            if(interactionResult != InteractionResult.PASS) return interactionResult;
            if(interactions.consume) return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public ItemStack output(BehaviorBuilder behaviorBuilder,ItemStack itemStack) {
        if(string == null) return itemStack;
        IItemHandler iItemHandler=BehaviorInteractions.inventory(behaviorBuilder,null,string,null,null);
        return iItemHandler == null ? itemStack : ItemHandlerHelper.insertItemStacked(iItemHandler,itemStack,false);
    }

    public static List<String> stringList(JsonElement jsonElement) {
        if(jsonElement == null) return List.of();
        if(!jsonElement.isJsonArray()) return List.of(jsonElement.getAsString());
        List<String> strings=new ArrayList<>();
        jsonElement.getAsJsonArray().forEach(element -> strings.add(element.getAsString()));
        return List.copyOf(strings);
    }

    public static List<BehaviorInteraction> behaviorInteraction(JsonElement jsonElement) {
        if(jsonElement == null) return List.of();
        List<BehaviorInteraction> behaviorInteractionList=new ArrayList<>();
        jsonElement.getAsJsonArray().forEach(element -> behaviorInteractionList.add(VirtualBehaviorDataRegistry.behaviorInteraction(element.getAsJsonObject())));
        return List.copyOf(behaviorInteractionList);
    }

    public static List<BehaviorCondition> behaviorConditions(JsonElement jsonElement) {
        if(jsonElement == null) return List.of();
        List<BehaviorCondition> conditionList=new ArrayList<>();
        jsonElement.getAsJsonArray().forEach(element -> conditionList.add(VirtualBehaviorDataRegistry.behaviorCondition(element.getAsJsonObject())));
        return List.copyOf(conditionList);
    }

    private static boolean value(List<BehaviorCondition> behaviorConditions,BehaviorBuilder behaviorBuilder,BehaviorInteraction.Interaction interaction) {
        return behaviorConditions.stream().allMatch(behaviorCondition -> behaviorCondition.value(behaviorBuilder,interaction));
    }

    private static InteractionResult use(List<BehaviorInteraction> behaviorInteractions,BehaviorBuilder behaviorBuilder,BehaviorInteraction.Interaction interaction) {
        return BehaviorInteractions.use(behaviorInteractions,behaviorBuilder,interaction);
    }

    private static final class Interaction {
        private final Set<String> stringSet;
        private final String string;
        private final boolean value;
        private final List<BehaviorInteraction> behaviorInteractionList;
        private final List<BehaviorCondition> behaviorConditionList;
        private final boolean consume;
        public Interaction(JsonObject jsonObject) {
            stringSet=Set.copyOf(stringList(jsonObject.get("sections")));
            string=GsonHelper.getAsString(jsonObject,"face","any");
            if(!Set.of("any","side","up","down","north","south","west","east").contains(string)) throw new IllegalArgumentException("Invalid direction " + string);
            value=GsonHelper.getAsBoolean(jsonObject,"empty",false);
            consume=GsonHelper.getAsBoolean(jsonObject,"consume",false);
            behaviorInteractionList=behaviorInteraction(jsonObject.get("interactions"));
            behaviorConditionList=behaviorConditions(jsonObject.get("conditions"));
        }
        boolean matches(BehaviorBuilder behaviorBuilder,BehaviorInteraction.Interaction interaction) {
            Direction direction=interaction.blockHitResult().getDirection();
            return (stringSet.isEmpty() || stringSet.contains(interaction.string())) && (!value || interaction.player().getItemInHand(interaction.interactionHand()).isEmpty()) && (string.equals("any") || string.equals("side") && direction.getAxis().isHorizontal() || string.equals(direction.getName())) && value(behaviorConditionList,behaviorBuilder,interaction);
        }
    }

}
