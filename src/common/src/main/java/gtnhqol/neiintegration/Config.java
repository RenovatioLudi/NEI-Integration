package gtnhqol.neiintegration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * config/neiintegration.cfg, in the Forge format GTNH writes. Every option is a boolean. Options, defaults and
 * comments are the ones in GTNH's config/Config.java and config/Defaults.java.
 */
public final class Config {

    public static final String INTEGRATIONS = "integrations";
    public static final String HANDLERS = "handlers";
    public static final String TOOLTIPS = "tooltips";

    /** The six tooltip lines, in the order they are added. */
    public static final String[] LINES = {"Unlocalized Name", "Internal Name", "Maximum Stack Size", "Burn Time",
            "Ore Dictionary Names", "Fluid Registry Info"};

    public record Option(String section, String key, boolean def, String comment, boolean needsRestart) {
    }

    private static final Map<String, Option> OPTIONS = new LinkedHashMap<>();
    private static final Map<String, Boolean> VALUES = new ConcurrentHashMap<>();
    private static Path file;
    private static boolean integrationAtStart = true;
    /** Run after every save, so that what follows the settings can catch up. The recipe viewer's plugin sets it. */
    public static Runnable onSave = () -> {
    };

    static {
        add(INTEGRATIONS, "Minecraft / Forge", true,
                "Whether to enable Minecraft / Forge integration. Disable if this part of the mod causes crashes.", true);
        add(HANDLERS, "Fluid Registry", false,
                "Shows information about registered fluids when looking them or related items up.", false);
        add(HANDLERS, "Ore Dictionary", false,
                "Shows information about items registered in the Ore Dictionary when looking up item usage.", false);
        line("Unlocalized Name", "Show the unlocalized name (example: 'tile.stone') of items.", "unlocalized names are");
        line("Internal Name", "Show the internal name (example: 'minecraft:stone') of items.", "internal names are");
        line("Maximum Stack Size", "Show the maximum stack size of items.", "maximum stack sizes are");
        line("Burn Time", "Show the burn time of items when used as furnace fuel.", "burn times are");
        line("Ore Dictionary Names", "Show the Ore Dictionary names of items.", "Ore Dictionary names are");
        line("Fluid Registry Info", "Show some fluid info on fluid-related items.", "fluid registry info is");
    }

    private Config() {
    }

    private static void add(String section, String key, boolean def, String comment, boolean restart) {
        OPTIONS.put(section + "/" + key, new Option(section, key, def, comment, restart));
    }

    private static void line(String key, String comment, String subject) {
        String they = subject.endsWith("is") ? "it" : "they";
        add(TOOLTIPS, key, false, comment, false);
        add(TOOLTIPS, key + " Shift", false, "If " + subject + " enabled, " + they + " will only be shown if the Shift key is held. "
                + "Effect stacks with Advanced if enabled.", false);
        add(TOOLTIPS, key + " Advanced", false, "If " + subject + " enabled, " + they
                + " will only be shown in advanced (F3+H) tooltips. Effect stacks with Shift if enabled.", false);
    }

    /** The options of one section, sorted by name as Forge lists them. */
    public static List<Option> section(String section) {
        List<Option> out = new ArrayList<>();
        for (Option o : OPTIONS.values()) {
            if (o.section().equals(section)) out.add(o);
        }
        out.sort((a, b) -> a.key().compareTo(b.key()));
        return out;
    }

    public static boolean get(String section, String key) {
        Option o = OPTIONS.get(section + "/" + key);
        if (o == null) throw new IllegalArgumentException("no option " + section + "/" + key);
        Boolean v = VALUES.get(section + "/" + key);
        return v == null ? o.def() : v;
    }

    public static void set(String section, String key, boolean value) {
        get(section, key); // the option must exist
        VALUES.put(section + "/" + key, value);
    }

    /**
     * Whether the "Minecraft / Forge" part, the pages and the dumps, was on when the game started. GTNH loads it once,
     * so a change needs a restart. The tooltip lines ignore it, as GTNH's do.
     */
    public static boolean integrationEnabled() {
        return integrationAtStart;
    }

    public static void load(Path path) {
        file = path;
        VALUES.clear();
        if (Files.exists(path)) {
            try {
                parse(Files.readAllLines(path, StandardCharsets.UTF_8));
            } catch (IOException | RuntimeException e) {
                NEIIntegration.LOGGER.error("Could not read {}", path, e);
            }
        }
        integrationAtStart = get(INTEGRATIONS, "Minecraft / Forge");
        save();
    }

    private static void parse(List<String> lines) {
        Pattern open = Pattern.compile("^\\s*\"?([A-Za-z0-9_.]+)\"?\\s*\\{\\s*$");
        Pattern entry = Pattern.compile("^\\s*B:\"?([^\"=]+?)\"?\\s*=\\s*(true|false)\\s*$", Pattern.CASE_INSENSITIVE);
        String section = null;
        for (String line : lines) {
            Matcher m = open.matcher(line);
            if (m.matches()) {
                section = m.group(1);
                continue;
            }
            if (line.trim().equals("}")) {
                section = null;
                continue;
            }
            m = entry.matcher(line);
            if (section != null && m.matches() && OPTIONS.containsKey(section + "/" + m.group(1))) {
                VALUES.put(section + "/" + m.group(1), Boolean.parseBoolean(m.group(2).toLowerCase()));
            }
        }
    }

    public static void save() {
        if (file == null) return;
        StringBuilder out = new StringBuilder("# Configuration file\n\n");
        for (String section : new String[] {HANDLERS, INTEGRATIONS, TOOLTIPS}) {
            out.append(section).append(" {\n");
            boolean first = true;
            for (Option o : section(section)) {
                if (!first) out.append('\n');
                first = false;
                out.append("    # ").append(o.comment()).append('\n');
                out.append("    B:\"").append(o.key()).append("\"=").append(get(section, o.key())).append('\n');
            }
            out.append("}\n\n\n");
        }
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, out.toString().stripTrailing() + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            NEIIntegration.LOGGER.error("Could not write {}", file, e);
        }
        onSave.run();
    }
}
