package gtnhqol.neiintegration.smoketest;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif

/** Test driver only: gives the driver JEI's runtime and helpers. */
@JeiPlugin
public final class SmokeJei implements IModPlugin {
    static volatile IJeiRuntime runtime;
    static volatile IJeiHelpers helpers;

    //#if >=26.1.2
    @Override
    public Identifier getPluginUid() {
        return gtnhqol.neiintegration.NEIIntegration.id("smoke_probe");
    }
    //#else
    @Override
    public ResourceLocation getPluginUid() {
        return gtnhqol.neiintegration.NEIIntegration.id("smoke_probe");
    }
    //#endif

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        helpers = registration.getJeiHelpers();
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime r) {
        runtime = r;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }
}
