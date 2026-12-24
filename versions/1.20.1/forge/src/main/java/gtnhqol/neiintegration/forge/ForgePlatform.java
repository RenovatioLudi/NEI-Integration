package gtnhqol.neiintegration.forge;

import gtnhqol.neiintegration.Platform;
import java.util.stream.Collectors;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModInfo;

final class ForgePlatform implements Platform {

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public int burnTime(ItemStack stack) {
        return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
    }

    private static IFluidHandlerItem handler(ItemStack stack) {
        return FluidUtil.getFluidHandler(stack.copy()).resolve().orElse(null);
    }

    @Override
    public Contents contents(ItemStack stack) {
        IFluidHandlerItem handler = handler(stack);
        if (handler == null) return null;
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack fluid = handler.getFluidInTank(tank);
            if (!fluid.isEmpty()) return new Contents(fluid.getFluid(), fluid.getAmount());
        }
        return null;
    }

    @Override
    public boolean isEmptyContainer(ItemStack stack) {
        // Forge gives a milk bucket a fluid tank that reads empty while no mod has asked for milk as a fluid
        if (stack.getItem() instanceof MilkBucketItem) return false;
        IFluidHandlerItem handler = handler(stack);
        if (handler == null || handler.getTanks() == 0) return false;
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            if (!handler.getFluidInTank(tank).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack drained(ItemStack stack) {
        IFluidHandlerItem handler = handler(stack);
        if (handler == null || handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).isEmpty()) {
            return ItemStack.EMPTY;
        }
        return handler.getContainer();
    }

    @Override
    public Component fluidName(Fluid fluid) {
        return fluid.getFluidType().getDescription();
    }

    @Override
    public FluidProps fluidProps(Fluid fluid) {
        FluidType type = fluid.getFluidType();
        return new FluidProps(type.getTemperature(), type.getLightLevel(), type.getDensity(), type.getViscosity(),
                type.isLighterThanAir());
    }

    @Override
    public List<String[]> loadedMods() {
        List<String[]> out = new ArrayList<>();
        var required = ModList.get().getMods().stream().flatMap(m -> m.getDependencies().stream())
                .filter(d -> d.isMandatory()).map(d -> d.getModId()).collect(Collectors.toSet());
        ModList.get().getMods().forEach(mod -> {
            boolean loaderMod = mod.getModId().equals("minecraft") || mod.getModId().equals("forge");
            out.add(new String[] {mod.getModId(), mod.getDisplayName(), mod.getVersion().toString(),
                    Boolean.toString(loaderMod), Platform.disableable(loaderMod, required.contains(mod.getModId())),
                    // what it loads after, as FML 1.7.10 listed: not what it loads before
                    mod.getDependencies().stream().filter(d -> d.getOrdering() != IModInfo.Ordering.BEFORE)
                            .map(d -> d.getModId()).toList().toString()});
        });
        return out;
    }
}
