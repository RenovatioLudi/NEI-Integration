package gtnhqol.neiintegration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//#if >=26.1.2
import net.minecraft.network.chat.contents.TranslatableContents;
//#endif
//#if 1.20.1
import net.minecraft.world.item.alchemy.PotionUtils;
//#else
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.alchemy.PotionContents;
//#endif
import net.minecraft.world.item.alchemy.Potions;

/** The item facts the tooltip lines, pages and dumps share. */
public final class Items {

    private Items() {
    }

    /**
     * Run when the client's tags change. A 1.20.1 server sends them after the recipes, so after the pages were made from
     * them. The recipe viewer's plugin sets it.
     */
    public static Runnable onTags = () -> {
    };

    public static String idOf(net.minecraft.resources.ResourceKey<?> key) {
        //#if <=1.21.1
        return key.location().toString();
        //#else
        return key.identifier().toString();
        //#endif
    }

    public static String registryName(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** GTNH's unlocalized name: the translation key. */
    public static String translationKey(ItemStack stack) {
        //#if >=26.1.2
        if (stack.getItemName().getContents() instanceof TranslatableContents t) return t.getKey();
        return stack.getItem().getDescriptionId();
        //#else
        return stack.getDescriptionId();
        //#endif
    }

    /** "1 minecraft:iron_ingot", the modern form of 1.7.10's ItemStack.toString. */
    public static String describe(ItemStack stack) {
        return stack.getCount() + " " + registryName(stack);
    }

    /** The item tags of a stack: the Ore Dictionary names. */
    public static List<String> tags(ItemStack stack) {
        List<String> out = new ArrayList<>();
        //#if >=26.1.2
        stack.typeHolder().tags().forEach(tag -> out.add(tag.location().toString()));
        //#else
        stack.getTags().forEach(tag -> out.add(tag.location().toString()));
        //#endif
        out.sort(String::compareTo);
        return out;
    }

    /** Every tag with its items, both in the order GTNH lists ore names and their items. */
    public static Map<String, List<Item>> allTags() {
        Map<String, List<Item>> out = new TreeMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            BuiltInRegistries.ITEM.wrapAsHolder(item).tags().forEach(tag ->
                    out.computeIfAbsent(tag.location().toString(), k -> new ArrayList<>()).add(item));
        }
        return out;
    }

    public static ItemStack one(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    public static boolean isWaterBottle(ItemStack stack) {
        if (stack.getItem() != net.minecraft.world.item.Items.POTION) return false;
        //#if 1.20.1
        return PotionUtils.getPotion(stack) == Potions.WATER;
        //#else
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.WATER);
        //#endif
    }

    /** The items that come in more than one kind (by their data), each with every kind a viewer could show. */
    public static Map<Item, List<ItemStack>> kinds() {
        Map<Item, Map<Object, ItemStack>> seen = new HashMap<>();
        for (ItemStack stack : everyStack()) {
            //#if 1.20.1
            Object data = stack.getTag();
            //#else
            Object data = stack.getComponentsPatch();
            //#endif
            seen.computeIfAbsent(stack.getItem(), item -> new LinkedHashMap<>()).putIfAbsent(data, stack);
        }
        Map<Item, List<ItemStack>> out = new HashMap<>();
        seen.forEach((item, stacks) -> {
            if (stacks.size() > 1) out.put(item, List.copyOf(stacks.values()));
        });
        return out;
    }

    /**
     * Every stack a viewer could show: each item's default stack and the creative tabs' contents, which hold the filled
     * containers that only exist with data on them.
     */
    public static List<ItemStack> everyStack() {
        List<ItemStack> out = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (!stack.isEmpty()) out.add(stack);
        }
        // the water bottle is one of GTNH's three registered containers, and only exists with data on it
        //#if 1.20.1
        out.add(PotionUtils.setPotion(new ItemStack(net.minecraft.world.item.Items.POTION), Potions.WATER));
        //#else
        out.add(PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, Potions.WATER));
        //#endif
        var client = net.minecraft.client.Minecraft.getInstance();
        var level = client.level;
        if (level != null) {
            // Not CreativeModeTabs.tryRebuildTabContents: it remembers what it built, so the creative screen would then
            // skip building its search. Filling each tab by itself leaves that memory alone. The operator flag is the
            // one the screen uses, so the screen's tabs stay as it would build them.
            boolean operator = client.options.operatorItemsTab().get() && client.player != null
                    && client.player.canUseGameMasterBlocks();
            var parameters = new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), operator, level.registryAccess());
            for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
                if (tab.getType() != CreativeModeTab.Type.CATEGORY) continue;
                // NEI Rewrite runs plugins on a loader thread, where the tabs must only be read
                if (client.isSameThread()) tab.buildContents(parameters);
                out.addAll(tab.getDisplayItems());
                out.addAll(tab.getSearchTabDisplayItems());
            }
        }
        return out;
    }
}
