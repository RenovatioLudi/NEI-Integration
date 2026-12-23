package gtnhqol.neiintegration.smoketest;

import com.mojang.blaze3d.platform.Window;
import gtnhqol.neiintegration.Config;
import gtnhqol.neiintegration.NEIIntegration;
import gtnhqol.neiintegration.Tooltips;
import gtnhqol.neiintegration.jei.FluidRegistryCategory;
import gtnhqol.neiintegration.jei.OreDictionaryCategory;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import javax.imageio.ImageIO;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.material.Fluid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//#if 1.20.1
import net.minecraft.world.item.alchemy.PotionUtils;
//#else
import net.minecraft.world.item.alchemy.PotionContents;
//#endif
//#if >=26.1.2
import mezz.jei.api.recipe.types.IRecipeType;
//#else
import mezz.jei.api.recipe.RecipeType;
//#endif

/**
 * NEI Integration's test driver. Never part of the mod's jar: each loader builds it with a small entry class into its
 * own jar ({@code tools/build.sh <mc> --driver}).
 *
 * <p>Runs the commands of {@code <game dir>/neiintegration-smoketest/script.txt} one per tick and writes PASS / FAIL
 * lines to {@code neiintegration-smoketest/out.log}.
 */
public final class NeiIntegrationSmoke {

    private static final Logger LOG = LoggerFactory.getLogger("NEIINTEGRATION-SMOKE");
    private static final String WORLD = "neiintegrationtest";

    private final Deque<String> queue = new ArrayDeque<>();
    private final Path dir = Path.of("neiintegration-smoketest").toAbsolutePath();
    private final Path out = dir.resolve("out.log");
    private final Set<String> dumped = new LinkedHashSet<>();
    private Boolean hadDumps;
    private int waitTicks, menuTicks, errors, passes, fails;
    private boolean started, waitingForWorld;
    private String section = "";
    /** The last located page's top left corner in window pixels. */
    private volatile int[] pageAt;

    public NeiIntegrationSmoke() {
        try {
            Files.createDirectories(dir.resolve("shots"));
            Files.writeString(out, "");
            Path script = dir.resolve("script.txt");
            if (Files.exists(script)) queue.addAll(Files.readAllLines(script));
        } catch (IOException e) {
            throw new RuntimeException("NEI Integration smoke test: cannot set up " + dir, e);
        }
        report("driver loaded");
    }

    /** Call at the end of every client tick. */
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (!SmokeVersion.menuUp(mc)) {
                menuTicks = 0;
                return;
            }
            if (++menuTicks < 40) return;
            started = true;
            report("READY title screen");
        }
        if (waitingForWorld) {
            if (mc.player == null || mc.level == null || SmokeVersion.screen(mc) != null) return;
            waitingForWorld = false;
            waitTicks = 100;
            report("IN_WORLD " + WORLD);
            return;
        }
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }
        while (!queue.isEmpty()) {
            String line = queue.poll().strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            try {
                run(mc, line);
            } catch (Throwable t) {
                errors++;
                StringWriter sw = new StringWriter();
                t.printStackTrace(new PrintWriter(sw));
                report("ERROR in '" + line + "': " + sw);
            }
            break;
        }
    }

    private void run(Minecraft mc, String line) throws Exception {
        String[] a = line.split("\\s+");
        Window w = mc.getWindow();
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "section" -> {
                section = line.substring(8).strip();
                report("== " + section);
            }
            case "world" -> {
                SmokeVersion.openWorld(mc, WORLD);
                waitingForWorld = true;
                report("opening world " + WORLD);
            }
            case "join" -> { // join <host:port>: a server, as from the multiplayer list
                SmokeVersion.join(mc, a[1]);
                waitingForWorld = true;
                report("joining " + a[1]);
            }
            case "wait" -> waitTicks = Integer.parseInt(a[1]);
            case "cmd" -> {
                String c = line.substring(line.indexOf(' ') + 1);
                mc.player.connection.sendCommand(c.startsWith("/") ? c.substring(1) : c);
                waitTicks = 10;
            }
            case "close" -> {
                Screen s = SmokeVersion.screen(mc);
                if (s != null) s.onClose();
                waitTicks = 5;
            }
            case "guiscale" -> {
                mc.options.guiScale().set(Integer.parseInt(a[1]));
                SmokeVersion.resizeGui(mc);
                waitTicks = 20;
                report("gui scale " + w.getGuiScale() + " (" + w.getGuiScaledWidth() + "x" + w.getGuiScaledHeight() + ")");
            }
            case "shift" -> {
                Tooltips.testShift = a[1].equals("on");
                report("shift " + a[1]);
            }
            case "cfg" -> { // cfg <section> <key words...> <true|false>
                String key = String.join(" ", java.util.Arrays.copyOfRange(a, 2, a.length - 1));
                Config.set(a[1], key, Boolean.parseBoolean(a[a.length - 1]));
                Config.save();
                report("set " + a[1] + " " + key + " = " + a[a.length - 1]);
            }
            case "restartcfg" -> { // what a game restart does to the settings
                Config.load(mc.gameDirectory.toPath().resolve("config/neiintegration.cfg"));
                report("settings read again, as at start");
            }
            case "screen" -> { // screen settings
                NEIIntegration.requestSettings();
                waitTicks = 10;
            }
            case "press" -> press(mc, line.substring(6).strip());
            case "esc" -> {
                Screen s = SmokeVersion.screen(mc);
                if (s != null) s.onClose(); // what Escape does on these screens
                waitTicks = 5;
            }
            case "page" -> page(a); // page <fluid|ore> <R|U> <ref>
            case "locate" -> view(mc, a[1], false); // locate <fluid|ore>: for over, without saving a shot
            case "over" -> { // over <x> <y>: the mouse, in GUI pixels from the last located page's corner
                Window win = mc.getWindow();
                double gx = pageAt[0] / (double) win.getGuiScale() + Integer.parseInt(a[1]);
                double gy = pageAt[1] / (double) win.getGuiScale() + Integer.parseInt(a[2]);
                SmokeVersion.move(mc, gx * win.getScreenWidth() / win.getGuiScaledWidth(), gy * win.getScreenHeight() / win.getGuiScaledHeight());
                waitTicks = 5;
            }
            case "mouse" -> { // mouse <x|bar> <y>: in GUI pixels of the whole window; bar is the settings scroll bar's x
                Window win = mc.getWindow();
                int wide = win.getGuiScaledWidth();
                double x = a[1].equals("bar") ? Math.min(wide / 2 + 163, wide - 3) : Double.parseDouble(a[1]);
                SmokeVersion.move(mc, x * win.getScreenWidth() / wide,
                        Double.parseDouble(a[2]) * win.getScreenHeight() / win.getGuiScaledHeight());
                waitTicks = 8;
            }
            case "down", "up" -> { // the left button held, for a drag: down, mouse <x> <y>, up
                SmokeVersion.button(mc, a[0].equals("down"));
                waitTicks = 5;
            }
            case "click" -> {
                SmokeVersion.click(mc);
                waitTicks = 10;
            }
            case "key" -> { // key <letter>
                SmokeVersion.pressKey(mc, SmokeVersion.keyCode(a[1]));
                waitTicks = 10;
            }
            case "view" -> view(mc, a[1], true); // view <fluid|ore>: saves <fluid|oredict><gui scale>.png
            case "shot" -> {
                shot(mc, a[1]);
                waitTicks = 8;
            }
            case "expect" -> expect(mc, line, a);
            case "print" -> report("PROBE " + String.join(" | ", tooltip(mc, a[1], a[2]).stream().map(Component::getString).toList()));
            case "dump" -> { // dump <id>: through the command, as a player would
                keepDump(mc, a[1]);
                mc.player.connection.sendCommand("neiintegration dump " + a[1]);
                waitTicks = 10;
            }
            case "quit" -> {
                restoreDumps(mc);
                report("QUIT errors=" + errors + " passes=" + passes + " fails=" + fails);
                mc.stop();
            }
            default -> {
                errors++;
                report("ERROR unknown command '" + line + "'");
            }
        }
    }

    // ---- expectations ----

    private void expect(Minecraft mc, String line, String[] a) throws IOException {
        switch (a[1]) {
            case "tip" -> { // expect tip <item> <normal|advanced> <has|lacks> <line>
                String text = after(line, 5);
                List<String> lines = tooltip(mc, a[2], a[3]).stream().map(c -> c.getString().strip()).toList();
                boolean has = lines.contains(text);
                check(line, a[4].equals("has") == has, String.join(" | ", lines));
            }
            case "color" -> { // expect color <item> <normal|advanced> <dark_gray|gray> <line prefix>
                String prefix = after(line, 5);
                String want = a[4].equals("dark_gray") ? "#555555" : "#AAAAAA";
                String got = "no such line";
                for (Component c : tooltip(mc, a[2], a[3])) {
                    if (!c.getString().strip().startsWith(prefix)) continue;
                    TextColor color = c.getStyle().getColor();
                    got = color == null ? "none" : String.format(Locale.ROOT, "#%06X", color.getValue());
                }
                check(line, got.equals(want), got);
            }
            case "order" -> { // expect order <item> <normal|advanced> <prefix>|<prefix>|...
                List<String> lines = tooltip(mc, a[2], a[3]).stream().map(c -> c.getString().strip()).toList();
                int at = -1;
                boolean ok = true;
                for (String prefix : after(line, 4).split("\\|")) {
                    int found = -1;
                    for (int i = at + 1; i < lines.size() && found < 0; i++) {
                        if (lines.get(i).startsWith(prefix)) found = i;
                    }
                    ok &= found >= 0;
                    at = Math.max(at, found);
                }
                check(line, ok, String.join(" | ", lines));
            }
            case "under" -> { // expect under <item id> <true|false>: the item the viewer has under the mouse
                var item = SmokeJei.runtime.getRecipesGui().getIngredientUnderMouse(VanillaTypes.ITEM_STACK);
                String got = item.map(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()).orElse("nothing");
                check(line, got.equals(a[2]) == Boolean.parseBoolean(a[3]), got);
            }
            case "registered" -> { // expect registered <fluid|ore> <true|false>
                boolean got = category(a[2]) != null;
                check(line, got == Boolean.parseBoolean(a[3]), String.valueOf(got));
            }
            case "pages" -> { // expect pages <fluid|ore> <R|U|all> [ref] <n|>=n>
                String want = a[a.length - 1];
                long got = a[3].equals("all") ? pages(a[2], null).size() : pages(a[2], focus(a[3], a[4])).size();
                boolean ok = want.startsWith(">=") ? got >= Long.parseLong(want.substring(2)) : got == Long.parseLong(want);
                check(line, ok, String.valueOf(got));
            }
            case "containers" -> { // expect containers <R|U> <item> <n|>=n>: filled containers on the first fluid page found
                String want = a[a.length - 1];
                long got = containers(focus(a[2], a[3]));
                boolean ok = want.startsWith(">=") ? got >= Long.parseLong(want.substring(2)) : got == Long.parseLong(want);
                check(line, ok, String.valueOf(got));
            }
            case "row" -> { // expect row <true|false> <name>: a settings row of that name is on the screen
                Screen s = SmokeVersion.screen(mc);
                String name = after(line, 3);
                boolean got = s != null && s.children().stream()
                        .anyMatch(c -> c instanceof AbstractWidget widget && widget.getMessage().getString().equals(name));
                check(line, got == Boolean.parseBoolean(a[2]), String.valueOf(got));
            }
            case "buttons" -> { // expect buttons <one word label> <0|some>
                Screen s = SmokeVersion.screen(mc);
                long got = s == null ? -1 : s.children().stream()
                        .filter(c -> c instanceof Button b && b.getMessage().getString().equals(a[2])).count();
                check(line, a[3].equals("0") ? got == 0 : got > 0, String.valueOf(got));
            }
            case "creativesearch" -> { // expect creativesearch <word>
                int found = SmokeVersion.creativeSearch(mc, a[2]);
                check(line, found > 0, String.valueOf(found));
            }
            case "screen" -> {
                Screen s = SmokeVersion.screen(mc);
                String got = s == null ? "none" : s.getClass().getSimpleName();
                check(line, got.equals(a[2]), got);
            }
            case "config" -> { // expect config <section> <key words...> <true|false>
                String key = String.join(" ", java.util.Arrays.copyOfRange(a, 3, a.length - 1));
                boolean got = Config.get(a[2], key);
                check(line, got == Boolean.parseBoolean(a[a.length - 1]), String.valueOf(got));
            }
            case "cfgfile" -> { // expect cfgfile <text>
                String file = Files.readString(mc.gameDirectory.toPath().resolve("config/neiintegration.cfg"));
                check(line, file.contains(after(line, 2)), "not in the file");
            }
            case "dump" -> { // expect dump <id> <header|has|none> [text]
                Path file = dump(mc, a[2]);
                if (a[3].equals("none")) {
                    check(line, !Files.exists(file), "the file exists");
                } else if (!Files.exists(file)) {
                    check(line, false, "no file");
                } else if (a[3].equals("header")) {
                    String first = Files.readAllLines(file, StandardCharsets.UTF_8).get(0);
                    check(line, first.equals(after(line, 4)), first);
                } else {
                    String text = Files.readString(file, StandardCharsets.UTF_8);
                    check(line, text.contains(after(line, 4)), text.lines().count() + " lines, without it");
                }
            }
            default -> {
                errors++;
                report("ERROR unknown expectation '" + line + "'");
            }
        }
    }

    /** The rest of the line after its first n words, spaces inside it kept. */
    private static String after(String line, int n) {
        String rest = line;
        for (int i = 0; i < n; i++) rest = rest.substring(rest.indexOf(' ') + 1).stripLeading();
        return rest;
    }

    private static ItemStack stack(String ref) {
        if (ref.equals("water_bottle")) {
            //#if 1.20.1
            return PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
            //#else
            return PotionContents.createItemStack(Items.POTION, Potions.WATER);
            //#endif
        }
        for (Item item : BuiltInRegistries.ITEM) {
            if (BuiltInRegistries.ITEM.getKey(item).toString().equals(ref)) return new ItemStack(item);
        }
        throw new IllegalArgumentException("no item " + ref);
    }

    private static List<Component> tooltip(Minecraft mc, String ref, String flag) {
        TooltipFlag f = flag.equals("advanced") ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL;
        //#if 1.20.1
        return stack(ref).getTooltipLines(mc.player, f);
        //#else
        return stack(ref).getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, f);
        //#endif
    }

    // ---- recipe pages ----

    private static IJeiRuntime jei() {
        IJeiRuntime rt = SmokeJei.runtime;
        if (rt == null) throw new IllegalStateException("no JEI runtime");
        return rt;
    }

    private static IRecipeCategory<?> category(String which) {
        String uid = NEIIntegration.MODID + ":" + (which.equals("fluid") ? "fluid_registry" : "ore_dictionary");
        for (IRecipeCategory<?> c : jei().getRecipeManager().createRecipeCategoryLookup().get().toList()) { // as a player
            if (c.getRecipeType().getUid().toString().equals(uid)) return c;
        }
        return null;
    }

    /** The filled containers the fluid page cycles through when it is opened by this lookup. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static long containers(IFocus<?> focus) {
        List<?> found = pages("fluid", focus);
        if (found.isEmpty()) return 0;
        IRecipeCategory category = category("fluid");
        var group = SmokeJei.helpers.getFocusFactory().createFocusGroup(List.of(focus));
        Optional<IRecipeLayoutDrawable<Object>> layout = jei().getRecipeManager()
                .createRecipeLayoutDrawable(category, (Object) found.get(0), group);
        return layout.orElseThrow().getRecipeSlotsView().getSlotViews(RecipeIngredientRole.OUTPUT).stream()
                .flatMap(slot -> slot.getItemStacks()).count();
    }

    private static IFocus<?> focus(String key, String ref) {
        RecipeIngredientRole role = key.equals("R") ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT;
        var factory = SmokeJei.helpers.getFocusFactory();
        if (ref.startsWith("fluid:")) {
            String id = ref.substring(6);
            for (Fluid fluid : BuiltInRegistries.FLUID) {
                if (BuiltInRegistries.FLUID.getKey(fluid).toString().equals(id)) return fluidFocus(role, fluid);
            }
            throw new IllegalArgumentException("no fluid " + id);
        }
        return factory.createFocus(role, VanillaTypes.ITEM_STACK, stack(ref));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static IFocus<?> fluidFocus(RecipeIngredientRole role, Fluid fluid) {
        var helper = (mezz.jei.api.helpers.IPlatformFluidHelper) SmokeJei.helpers.getPlatformFluidHelper();
        //#if 1.20.1
        Object ingredient = helper.create(fluid, helper.bucketVolume());
        //#else
        Object ingredient = helper.create(BuiltInRegistries.FLUID.wrapAsHolder(fluid), helper.bucketVolume());
        //#endif
        return SmokeJei.helpers.getFocusFactory().createFocus(role, helper.getFluidIngredientType(), ingredient);
    }

    private static List<?> pages(String which, IFocus<?> focus) {
        if (category(which) == null) return List.of();
        //#if >=26.1.2
        IRecipeType<?> type = which.equals("fluid") ? FluidRegistryCategory.TYPE : OreDictionaryCategory.TYPE;
        //#else
        RecipeType<?> type = which.equals("fluid") ? FluidRegistryCategory.TYPE : OreDictionaryCategory.TYPE;
        //#endif
        var lookup = jei().getRecipeManager().createRecipeLookup(type);
        if (focus != null) lookup.limitFocus(List.of(focus));
        return lookup.get().toList();
    }

    @SuppressWarnings("unchecked")
    private static <T> void show(IRecipeCategory<T> category, List<?> pages, IFocus<?> focus) {
        jei().getRecipesGui().showRecipes(category, (List<T>) pages, List.of(focus));
    }

    private void page(String[] a) throws ReflectiveOperationException {
        IRecipeCategory<?> category = category(a[1]);
        IFocus<?> focus = focus(a[2], a[3]);
        List<?> pages = category == null ? List.of() : pages(a[1], focus);
        if (pages.isEmpty()) {
            check("page " + a[1] + " " + a[2] + " " + a[3] + " exists", false, "none");
            return;
        }
        show(category, pages, focus);
        // the mouse is parked clear of the page: a tooltip over it would hide what view() looks for
        Minecraft mc = Minecraft.getInstance();
        SmokeVersion.move(mc, 20, mc.getWindow().getScreenHeight() * 0.42);
        waitTicks = 30;
        report("opened " + String.join(" ", a));
    }

    /** The page's 160x65 area, found by the parts its background draws alone, as the reference crops do. */
    private void view(Minecraft mc, String which, boolean save) throws IOException {
        int scale = (int) mc.getWindow().getGuiScale();
        String texture = which.equals("fluid") ? "textures/fluid_registry.png" : "textures/basic_processing.png";
        String name = (which.equals("fluid") ? "fluid" : "oredict") + scale;
        int[][] clear = which.equals("fluid")
                ? new int[][] {{0, 0, 30, 65}, {130, 0, 24, 65}, {30, 0, 100, 3}, {30, 61, 100, 4}, {92, 43, 15, 16},
                        {51, 43, 18, 17}}
                : new int[][] {{0, 0, 42, 65}, {127, 0, 27, 65}, {69, 22, 23, 16}, {0, 46, 154, 19}};
        BufferedImage tex;
        try (InputStream in = mc.getResourceManager().getResource(NEIIntegration.id(texture)).orElseThrow().open()) {
            tex = ImageIO.read(in);
        }
        Path file = dir.resolve("shots").resolve(save ? name + ".png" : "locate.png");
        pageAt = null;
        SmokeVersion.screenshot(mc, image -> {
            try (image) {
                image.writeToFile(file);
                BufferedImage full = ImageIO.read(file.toFile());
                int[] at = find(full, tex, clear, scale);
                if (at == null) {
                    fails++;
                    report("FAIL " + section + ": the " + which + " page is not on screen");
                    return;
                }
                pageAt = at;
                BufferedImage crop = new BufferedImage(full.getWidth(), full.getHeight(), BufferedImage.TYPE_INT_RGB);
                crop.createGraphics().drawImage(full.getSubimage(at[0], at[1], 160 * scale, 65 * scale), 0, 0, null);
                ImageIO.write(crop, "png", file.toFile());
                report("VIEW " + name + " at " + at[0] + "," + at[1] + ", " + at[2] + " background pixels differ");
            } catch (IOException e) {
                errors++;
                report("ERROR view " + file + ": " + e);
            }
        });
        waitTicks = 40;
    }

    private static boolean differs(int a, int b) {
        return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) > 24 || Math.abs((a >> 8 & 255) - (b >> 8 & 255)) > 24
                || Math.abs((a & 255) - (b & 255)) > 24;
    }

    /**
     * The page's top left corner on screen and how many texture-only pixels differ there, or null. The page is found by
     * what only it has, the light and dark borders of its slots and tank (the plain panel is everywhere), as
     * the reference cropping does.
     */
    private static int[] find(BufferedImage screen, BufferedImage tex, int[][] clear, int scale) {
        List<int[]> edge = new ArrayList<>();
        for (int y = 0; y < 65 * scale; y++) {
            for (int x = 0; x < 160 * scale; x++) {
                int c = tex.getRGB(x / scale, y / scale);
                int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
                if (Math.min(r, Math.min(g, b)) > 250 || Math.max(r, Math.max(g, b)) < 60) edge.add(new int[] {x, y, c});
            }
        }
        List<int[]> samples = new ArrayList<>();
        for (int i = 0; i < edge.size(); i += Math.max(1, edge.size() / 200)) samples.add(edge.get(i));
        int limit = samples.size() / 10;
        int[] best = null;
        for (int oy = 0; oy + 65 * scale <= screen.getHeight(); oy++) {
            for (int ox = 0; ox + 160 * scale <= screen.getWidth(); ox++) {
                int bad = 0;
                int max = best == null ? limit : Math.min(limit, best[2] - 1);
                for (int[] s : samples) {
                    if (differs(screen.getRGB(ox + s[0], oy + s[1]), s[2]) && ++bad > max) break;
                }
                if (bad <= max) best = new int[] {ox, oy, bad};
            }
        }
        if (best == null) return null;
        int differing = 0;
        for (int[] r : clear) {
            for (int y = r[1] * scale; y < (r[1] + r[3]) * scale; y++) {
                for (int x = r[0] * scale; x < (r[0] + r[2]) * scale; x++) {
                    if (differs(screen.getRGB(best[0] + x, best[1] + y), tex.getRGB(x / scale, y / scale))) differing++;
                }
            }
        }
        best[2] = differing;
        return best;
    }

    // ---- screens ----

    /** Clicks the first button with that label, through the game's mouse handler. */
    private void press(Minecraft mc, String label) throws ReflectiveOperationException {
        Screen screen = SmokeVersion.screen(mc);
        if (screen != null) {
            for (var child : screen.children()) {
                if (child instanceof Button button && button.getMessage().getString().equals(label)) {
                    move(mc, button);
                    SmokeVersion.click(mc);
                    waitTicks = 10;
                    report("pressed " + label);
                    return;
                }
            }
        }
        check("a button labelled " + label, false, "none on " + screen);
    }

    private static void move(Minecraft mc, AbstractWidget widget) throws ReflectiveOperationException {
        Window w = mc.getWindow();
        double gx = widget.getX() + widget.getWidth() / 2.0;
        double gy = widget.getY() + widget.getHeight() / 2.0;
        SmokeVersion.move(mc, gx * w.getScreenWidth() / w.getGuiScaledWidth(), gy * w.getScreenHeight() / w.getGuiScaledHeight());
    }

    // ---- dumps ----

    private static Path dump(Minecraft mc, String id) {
        return mc.gameDirectory.toPath().resolve("dumps").resolve(id + ".csv");
    }

    /** A dump that was already in the instance is set aside, and put back at the end. */
    private void keepDump(Minecraft mc, String id) throws IOException {
        Path file = dump(mc, id);
        if (hadDumps == null) hadDumps = Files.isDirectory(file.getParent());
        if (!dumped.add(id)) return;
        if (Files.exists(file)) {
            Path kept = file.getParent().resolve(".neiintegration-smoketest").resolve(file.getFileName());
            Files.createDirectories(kept.getParent());
            Files.move(file, kept, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void restoreDumps(Minecraft mc) throws IOException {
        for (String id : dumped) {
            Path file = dump(mc, id);
            Path kept = file.getParent().resolve(".neiintegration-smoketest").resolve(file.getFileName());
            if (Files.exists(file)) Files.copy(file, dir.resolve("shots").resolve(id + ".csv"), StandardCopyOption.REPLACE_EXISTING);
            Files.deleteIfExists(file);
            if (Files.exists(kept)) Files.move(kept, file);
        }
        if (!dumped.isEmpty()) {
            Path folder = dump(mc, "x").getParent();
            Files.deleteIfExists(folder.resolve(".neiintegration-smoketest"));
            if (hadDumps != null && !hadDumps && Files.isDirectory(folder)) {
                try (var left = Files.list(folder)) {
                    if (left.findAny().isEmpty()) Files.delete(folder);
                }
            }
        }
    }

    // ---- plumbing ----

    private void shot(Minecraft mc, String name) {
        Path file = dir.resolve("shots").resolve(name + ".png");
        SmokeVersion.screenshot(mc, image -> {
            try (image) {
                image.writeToFile(file);
                report("SHOT " + name + " " + image.getWidth() + "x" + image.getHeight() + " gui=" + mc.getWindow().getGuiScale());
            } catch (IOException e) {
                errors++;
                report("ERROR screenshot " + file + ": " + e);
            }
        });
    }

    private void check(String what, boolean ok, String got) {
        if (ok) passes++;
        else fails++;
        report((ok ? "PASS " : "FAIL ") + section + ": " + what + (ok ? "" : "  -> got: " + got));
    }

    private synchronized void report(String msg) {
        LOG.info("[NEIINTEGRATION-SMOKE] {}", msg);
        try {
            Files.writeString(out, msg + "\n", StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
