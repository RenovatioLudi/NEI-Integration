package gtnhqol.neiintegration.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import gtnhqol.neiintegration.Dumps;
import gtnhqol.neiintegration.NEIIntegration;

/**
 * {@code /neiintegration} opens the settings, {@code /neiintegration dump <name>} writes one dump. The builder is plain
 * Brigadier, so every loader's client command source takes it.
 */
public final class Commands {

    private Commands() {
    }

    public static <S> LiteralArgumentBuilder<S> build() {
        return LiteralArgumentBuilder.<S>literal(NEIIntegration.MODID)
                .executes(context -> {
                    NEIIntegration.requestSettings();
                    return 1;
                })
                //#if >=26.4
                .then(Commands.<S>dumps());
                //#else
                .then(LiteralArgumentBuilder.<S>literal("dump")
                        .then(RequiredArgumentBuilder.<S, String>argument("name", StringArgumentType.word())
                                .suggests((context, builder) -> {
                                    for (String id : Dumps.IDS) builder.suggest(id);
                                    return builder.buildFuture();
                                })
                                .executes(context -> {
                                    NEIIntegration.requestDump(StringArgumentType.getString(context, "name"));
                                    return 1;
                                })));
                //#endif
    }
    //#if >=26.4

    /** One literal per name: NeoForge 26.4 crashes on joining a world if a client command brings its own suggestions. */
    private static <S> LiteralArgumentBuilder<S> dumps() {
        LiteralArgumentBuilder<S> dump = LiteralArgumentBuilder.<S>literal("dump");
        for (String id : Dumps.IDS) {
            dump.then(LiteralArgumentBuilder.<S>literal(id).executes(context -> {
                NEIIntegration.requestDump(id);
                return 1;
            }));
        }
        // any other word still reaches the usage line, as with the argument on older versions
        dump.then(RequiredArgumentBuilder.<S, String>argument("name", StringArgumentType.word()).executes(context -> {
            NEIIntegration.requestDump(StringArgumentType.getString(context, "name"));
            return 1;
        }));
        return dump;
    }
    //#endif
}
