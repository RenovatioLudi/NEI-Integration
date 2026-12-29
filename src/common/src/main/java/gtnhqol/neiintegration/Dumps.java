package gtnhqol.neiintegration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
//#if >=26.1.2
import net.minecraft.world.entity.EntitySpawnReason;
//#endif
//#if >=26.2
import net.minecraft.world.entity.EntitySpawnRequest;
//#endif
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/**
 * The ten CSV dumps of GTNH's mods/mcforge/dumpers, written the way NEI's DataDumper writes them: a header line, then
 * one line per row in {@code dumps/<id>.csv}, and a chat line naming the file.
 */
public final class Dumps {

    /** In the order MCForgeDumpers adds them. */
    public static final String[] IDS = {"loadedmod", "chestloot", "dimension", "entity", "tileentity", "oredict",
            "fluid", "fluidcontainer", "recipehandler", "inventory"};

    /** The recipe category class names, filled in by the JEI plugin once the viewer runs. */
    public static Supplier<List<String>> recipeHandlers = List::of;

    private Dumps() {
    }

    /** On a server of its own the loot tables are out of reach: nothing is written, so an earlier file stays. */
    static boolean lootOutOfReach(String id) {
        Minecraft mc = Minecraft.getInstance();
        return id.equals("chestloot") && mc.level != null && mc.getSingleplayerServer() == null;
    }

    /** Writes one dump; an error is logged and nothing is said in chat, as NEI does. */
    public static void run(String id) {
        Minecraft mc = Minecraft.getInstance();
        if (lootOutOfReach(id)) {
            if (mc.player != null) mc.player.sendSystemMessage(Component.translatable("neiintegration.dump.server"));
            return;
        }
        try {
            Path file = mc.gameDirectory.toPath().resolve("dumps").resolve(id + ".csv");
            write(file, header(id), rows(id));
            if (mc.player != null) {
                mc.player.sendSystemMessage(Component.translatable("neiintegration.dump.done",
                        Component.translatable("neiintegration.dump." + id), "dumps/" + id + ".csv"));
            }
        } catch (Exception | LinkageError e) {
            NEIIntegration.LOGGER.error("Error dumping {}", id, e);
        }
    }

    private static void write(Path file, String[] header, List<String[]> rows) throws IOException {
        StringBuilder out = new StringBuilder(line(header)).append('\n');
        for (String[] row : rows) out.append(line(row)).append('\n');
        Files.createDirectories(file.getParent());
        Files.writeString(file, out.toString(), StandardCharsets.UTF_8);
    }

    /** NEI's DataDumper.concat. */
    public static String line(String[] cells) {
        StringBuilder out = new StringBuilder();
        for (String cell : cells) {
            if (out.length() > 0) out.append(',');
            if (cell == null) cell = "null";
            if (cell.indexOf(',') > 0 || cell.indexOf('"') > 0) cell = '"' + cell.replace("\"", "\"\"") + '"';
            out.append(cell);
        }
        return out.toString();
    }

    public static String[] header(String id) {
        return switch (id) {
            case "loadedmod" -> new String[] {"ID", "Name", "Version", "Custom Container", "Disableable", "Dependencies"};
            case "chestloot" -> new String[] {"Chest Type", "ItemStack", "Item Display Name", "Item ID", "Weight"};
            case "dimension" -> new String[] {"ID", "Provider ID", "Provider Class Name"};
            case "entity" -> new String[] {"Mod", "ID", "Name", "Class Name"};
            case "tileentity" -> new String[] {"Class Name", "Registered Name"};
            case "oredict" -> new String[] {"Ore Name", "ItemStack", "Item ID", "Display Name", "Wildcard"};
            case "fluid" -> new String[] {"ID", "Name", "Localized Name", "Temperature", "Luminosity", "Density",
                    "Viscosity", "Placeable", "Block ID", "Block Class"};
            case "fluidcontainer" -> new String[] {"Fluid", "Amount", "Empty Container", "Empty Container Display Name",
                    "Empty Container Item", "Filled Container", "Filled Container Display Name", "Filled Container Item"};
            case "recipehandler" -> new String[] {"Class Name", "Type"};
            case "inventory" -> new String[] {"Slot", "Display Name", "Amount", "Damage", "Max Damage", "Item ID",
                    "Unlocalized Name", "Item Class", "NBT"};
            default -> throw new IllegalArgumentException("no dump " + id);
        };
    }

    public static List<String[]> rows(String id) {
        return switch (id) {
            case "loadedmod" -> NEIIntegration.platform().loadedMods();
            case "chestloot" -> ChestLoot.rows();
            case "dimension" -> dimensions();
            case "entity" -> entities();
            case "tileentity" -> tileEntities();
            case "oredict" -> oreDictionary();
            case "fluid" -> fluids();
            case "fluidcontainer" -> fluidContainers();
            case "recipehandler" -> recipeHandlerRows();
            case "inventory" -> inventory();
            default -> throw new IllegalArgumentException("no dump " + id);
        };
    }

    private static List<String[]> dimensions() {
        List<String[]> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return out;
        var server = mc.getSingleplayerServer();
        if (server != null) {
            for (Level level : server.getAllLevels()) {
                var generator = ((net.minecraft.server.level.ServerLevel) level).getChunkSource().getGenerator();
                out.add(new String[] {Items.idOf(level.dimension()), typeOf(level), generator.getClass().getName()});
            }
        } else {
            for (ResourceKey<Level> key : mc.getConnection().levels()) {
                boolean here = key.equals(mc.level.dimension());
                out.add(new String[] {Items.idOf(key), here ? typeOf(mc.level) : "-", "-"});
            }
        }
        out.sort(Comparator.comparing(row -> row[0]));
        return out;
    }

    private static String typeOf(Level level) {
        return level.dimensionTypeRegistration().unwrapKey().map(Items::idOf).orElse("-");
    }

    private static List<String[]> entities() {
        List<String[]> out = new ArrayList<>();
        Level level = Minecraft.getInstance().level;
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            String mod = name.startsWith("minecraft:") ? "(global)" : name.substring(0, name.indexOf(':'));
            out.add(new String[] {mod, Integer.toString(BuiltInRegistries.ENTITY_TYPE.getId(type)), name,
                    entityClass(type, level)});
        }
        out.sort(Comparator.<String[], Boolean>comparing(row -> !row[0].equals("(global)"))
                .thenComparing(row -> row[0])
                .thenComparingInt(row -> Integer.parseInt(row[1])));
        return out;
    }

    /** A type does not say its class, so one entity is made (and thrown away) to ask. */
    private static String entityClass(EntityType<?> type, Level level) {
        if (level == null) return "-";
        try {
            //#if <=1.21.1
            Entity entity = type.create(level);
            //#elif 26.1.2
            Entity entity = type.create(level, EntitySpawnReason.COMMAND);
            //#else
            // the checks would make nothing of a monster in Peaceful
            Entity entity = type.create(level, new EntitySpawnRequest(EntitySpawnReason.COMMAND, true));
            //#endif
            return entity == null ? "-" : entity.getClass().getName();
        } catch (Exception | LinkageError e) {
            return "-";
        }
    }

    private static List<String[]> tileEntities() {
        List<String[]> out = new ArrayList<>();
        for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            String name = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type).toString();
            out.add(new String[] {blockEntityClass(type), name});
        }
        out.sort(Comparator.comparing((String[] row) -> row[0]).thenComparing(row -> row[1]));
        return out;
    }

    private static String blockEntityClass(BlockEntityType<?> type) {
        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState state = block.defaultBlockState();
            if (!type.isValid(state)) continue;
            try {
                BlockEntity entity = type.create(BlockPos.ZERO, state);
                if (entity != null) return entity.getClass().getName();
            } catch (Exception | LinkageError e) {
                return "-";
            }
        }
        return "-";
    }

    private static List<String[]> oreDictionary() {
        List<String[]> out = new ArrayList<>();
        for (Map.Entry<String, List<Item>> tag : Items.allTags().entrySet()) {
            for (Item item : tag.getValue()) {
                ItemStack stack = new ItemStack(item);
                out.add(new String[] {tag.getKey(), Items.describe(stack), Items.registryName(stack),
                        stack.getHoverName().getString(), "false"});
            }
        }
        return out;
    }

    private static List<String[]> fluids() {
        List<String[]> out = new ArrayList<>();
        for (Fluid fluid : FluidContainers.fluids()) {
            Platform.FluidProps props = NEIIntegration.platform().fluidProps(fluid);
            Block block = fluid.defaultFluidState().createLegacyBlock().getBlock();
            boolean placeable = block != Blocks.AIR;
            out.add(new String[] {Integer.toString(BuiltInRegistries.FLUID.getId(fluid)),
                    BuiltInRegistries.FLUID.getKey(fluid).toString(),
                    NEIIntegration.platform().fluidName(fluid).getString(), Integer.toString(props.temperature()),
                    Integer.toString(props.luminosity()), props.density() == null ? "-" : props.density().toString(),
                    props.viscosity() == null ? "-" : props.viscosity().toString(), Boolean.toString(placeable),
                    placeable ? BuiltInRegistries.BLOCK.getKey(block).toString() : null,
                    placeable ? block.getClass().getName() : null});
        }
        return out;
    }

    private static List<String[]> fluidContainers() {
        List<String[]> out = new ArrayList<>();
        List<FluidContainers.Pair> pairs = FluidContainers.pairs(Items.everyStack());
        pairs.sort(Comparator.comparing(pair -> BuiltInRegistries.FLUID.getKey(pair.fluid()).toString()));
        for (FluidContainers.Pair pair : pairs) {
            out.add(new String[] {BuiltInRegistries.FLUID.getKey(pair.fluid()).toString(), Long.toString(pair.mb()),
                    Items.describe(pair.empty()), pair.empty().getHoverName().getString(), Items.registryName(pair.empty()),
                    Items.describe(pair.filled()), pair.filled().getHoverName().getString(),
                    Items.registryName(pair.filled())});
        }
        return out;
    }

    private static List<String[]> recipeHandlerRows() {
        List<String[]> out = new ArrayList<>();
        List<String> names = recipeHandlers.get();
        for (String type : new String[] {"crafting", "usage"}) {
            for (String name : names) out.add(new String[] {name, type});
        }
        return out;
    }

    private static List<String[]> inventory() {
        List<String[]> out = new ArrayList<>();
        Player player = Minecraft.getInstance().player;
        if (player == null) return out;
        for (int slot = 0; slot < 36; slot++) add(out, player.getInventory().getItem(slot), slot);
        EquipmentSlot[] armor = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (int i = 0; i < armor.length; i++) add(out, player.getItemBySlot(armor[i]), 100 + i);
        add(out, player.getItemBySlot(EquipmentSlot.OFFHAND), 40);
        return out;
    }

    private static void add(List<String[]> out, ItemStack stack, int slot) {
        if (stack.isEmpty()) return;
        //#if 1.20.1
        String data = stack.getTag() != null ? stack.getTag().toString() : "";
        //#else
        String data = stack.getComponentsPatch().isEmpty() ? "" : stack.getComponentsPatch().toString();
        //#endif
        out.add(new String[] {Integer.toString(slot), stack.getHoverName().getString(), Integer.toString(stack.getCount()),
                Integer.toString(stack.getDamageValue()), Integer.toString(stack.getMaxDamage()),
                Items.registryName(stack), Items.translationKey(stack), stack.getItem().getClass().getName(), data});
    }
}
