package gtnhqol.neiintegration.neoforge;

import gtnhqol.neiintegration.Platform;
import net.neoforged.neoforgespi.language.IModInfo;
import java.util.stream.Collectors;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
//#if <=26.2
import net.minecraft.world.item.crafting.RecipeType;
//#endif
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.capabilities.Capabilities;
//#if <=26.3
import net.neoforged.neoforge.fluids.FluidType;
//#else
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
//#endif
//#if >=26.3
import gtnhqol.neiintegration.Fuel;
//#endif
//#if 1.21.1
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
//#else
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.minecraft.core.NonNullList;
import net.neoforged.neoforge.transfer.transaction.Transaction;
//#endif

final class NeoForgePlatform implements Platform {

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    //#if 1.21.1
    @Override
    public int burnTime(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING);
    }
    //#elif <=26.2
    @Override
    public int burnTime(ItemStack stack) {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : stack.getBurnTime(RecipeType.SMELTING, level.fuelValues());
    }
    //#else
    @Override
    public int burnTime(ItemStack stack) {
        return Fuel.burnTime(stack);
    }
    //#endif

    //#if 1.21.1
    private static IFluidHandlerItem handler(ItemStack stack) {
        return stack.getCapability(Capabilities.FluidHandler.ITEM);
    }

    @Override
    public Contents contents(ItemStack stack) {
        IFluidHandlerItem handler = handler(stack.copy());
        if (handler == null) return null;
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack fluid = handler.getFluidInTank(tank);
            if (!fluid.isEmpty()) return new Contents(fluid.getFluid(), fluid.getAmount());
        }
        return null;
    }

    @Override
    public boolean isEmptyContainer(ItemStack stack) {
        IFluidHandlerItem handler = handler(stack.copy());
        if (handler == null || handler.getTanks() == 0) return false;
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            if (!handler.getFluidInTank(tank).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack drained(ItemStack stack) {
        IFluidHandlerItem handler = handler(stack.copy());
        if (handler == null || handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).isEmpty()) {
            return ItemStack.EMPTY;
        }
        return handler.getContainer();
    }
    //#else
    @Override
    public Contents contents(ItemStack stack) {
        ResourceHandler<FluidResource> handler = ItemAccess.forStack(stack.copy()).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) return null;
        for (int i = 0; i < handler.size(); i++) {
            FluidResource fluid = handler.getResource(i);
            long amount = handler.getAmountAsLong(i);
            if (!fluid.isEmpty() && amount > 0) return new Contents(fluid.getFluid(), amount);
        }
        return null;
    }

    @Override
    public boolean isEmptyContainer(ItemStack stack) {
        ResourceHandler<FluidResource> handler = ItemAccess.forStack(stack.copy()).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null || handler.size() == 0) return false;
        for (int i = 0; i < handler.size(); i++) {
            if (!handler.getResource(i).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack drained(ItemStack stack) {
        // ItemAccess.forStack never lets the item change, and draining a bucket turns it into another item
        var slot = new ItemStacksResourceHandler(NonNullList.of(ItemStack.EMPTY, stack.copy()));
        ItemAccess access = ItemAccess.forHandlerIndexStrict(slot, 0);
        ResourceHandler<FluidResource> handler = access.getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) return ItemStack.EMPTY;
        for (int i = 0; i < handler.size(); i++) {
            FluidResource fluid = handler.getResource(i);
            int amount = handler.getAmountAsInt(i);
            if (fluid.isEmpty() || amount <= 0) continue;
            // Read what is left, then drop the transaction so nothing changes.
            try (Transaction tx = Transaction.openRoot()) {
                if (handler.extract(i, fluid, amount, tx) <= 0) return ItemStack.EMPTY;
                return access.getResource().toStack(1);
            }
        }
        return ItemStack.EMPTY;
    }
    //#endif

    //#if <=26.3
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
    //#else
    @Override
    public Component fluidName(Fluid fluid) {
        return fluid.getDescription();
    }

    // 26.4 has no fluid types: temperature is a data map (in kelvin), density and viscosity are gone.
    @Override
    public FluidProps fluidProps(Fluid fluid) {
        var temperature = fluid.builtInRegistryHolder().getData(NeoForgeDataMaps.FLUID_TEMPERATURES);
        return new FluidProps(temperature == null ? 0 : temperature.kelvin(), fluid.getLightEmission(), null, null,
                fluid.builtInRegistryHolder().is(Tags.Fluids.GASEOUS));
    }
    //#endif

    @Override
    public List<String[]> loadedMods() {
        List<String[]> out = new ArrayList<>();
        var required = ModList.get().getMods().stream().flatMap(m -> m.getDependencies().stream())
                .filter(d -> d.getType() == IModInfo.DependencyType.REQUIRED).map(d -> d.getModId()).collect(Collectors.toSet());
        ModList.get().getMods().forEach(mod -> {
            boolean loaderMod = mod.getModId().equals("minecraft") || mod.getModId().equals("neoforge");
            out.add(new String[] {mod.getModId(), mod.getDisplayName(), mod.getVersion().toString(),
                    Boolean.toString(loaderMod), Platform.disableable(loaderMod, required.contains(mod.getModId())),
                    // what it loads after, as FML 1.7.10 listed: not what it loads before, or cannot run with
                    mod.getDependencies().stream()
                            .filter(d -> d.getType() == IModInfo.DependencyType.REQUIRED
                                    || d.getType() == IModInfo.DependencyType.OPTIONAL)
                            .filter(d -> d.getOrdering() != IModInfo.Ordering.BEFORE)
                            .map(d -> d.getModId()).toList().toString()});
        });
        return out;
    }
}
