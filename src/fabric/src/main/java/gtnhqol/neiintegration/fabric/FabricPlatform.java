package gtnhqol.neiintegration.fabric;

import gtnhqol.neiintegration.Platform;
import net.fabricmc.loader.api.metadata.ModDependency;
import java.util.stream.Collectors;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
//#if <=1.21.1
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
//#endif

final class FabricPlatform implements Platform {

    /** Droplets in one millibucket. */
    private static final long PER_MB = FluidConstants.BUCKET / 1000;

    /** A one-item inventory the fluid API can change and give back. */
    private static final class Slot extends SingleVariantStorage<ItemVariant> {
        Slot(ItemStack stack) {
            variant = ItemVariant.of(stack);
            amount = 1;
        }

        @Override
        protected ItemVariant getBlankVariant() {
            return ItemVariant.blank();
        }

        @Override
        protected long getCapacity(ItemVariant item) {
            return 64;
        }
    }

    @Override
    public Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public int burnTime(ItemStack stack) {
        //#if <=1.21.1
        return AbstractFurnaceBlockEntity.getFuel().getOrDefault(stack.getItem(), 0);
        //#elif <=26.2
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : level.fuelValues().burnDuration(stack);
        //#else
        return gtnhqol.neiintegration.Fuel.burnTime(stack);
        //#endif
    }

    private static Storage<FluidVariant> storage(ItemStack stack, Slot slot) {
        return ContainerItemContext.ofSingleSlot(slot).find(FluidStorage.ITEM);
    }

    @Override
    public Contents contents(ItemStack stack) {
        Storage<FluidVariant> storage = storage(stack, new Slot(stack));
        if (storage == null) return null;
        for (StorageView<FluidVariant> view : storage) {
            if (!view.isResourceBlank() && view.getAmount() > 0) {
                return new Contents(view.getResource().getFluid(), view.getAmount() / PER_MB);
            }
        }
        return null;
    }

    @Override
    public boolean isEmptyContainer(ItemStack stack) {
        Storage<FluidVariant> storage = storage(stack, new Slot(stack));
        if (storage == null || !storage.supportsInsertion()) return false;
        for (StorageView<FluidVariant> view : storage) {
            if (!view.isResourceBlank() && view.getAmount() > 0) return false;
        }
        return true;
    }

    @Override
    public ItemStack drained(ItemStack stack) {
        Slot slot = new Slot(stack);
        Storage<FluidVariant> storage = storage(stack, slot);
        if (storage == null) return ItemStack.EMPTY;
        for (StorageView<FluidVariant> view : storage) {
            if (view.isResourceBlank() || view.getAmount() <= 0) continue;
            // Read what is left, then drop the transaction so nothing changes.
            try (Transaction tx = Transaction.openOuter()) {
                if (view.extract(view.getResource(), view.getAmount(), tx) <= 0 || slot.variant.isBlank()) {
                    return ItemStack.EMPTY;
                }
                return slot.variant.toStack(1);
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public Component fluidName(Fluid fluid) {
        return FluidVariantAttributes.getName(FluidVariant.of(fluid));
    }

    @Override
    public FluidProps fluidProps(Fluid fluid) {
        FluidVariant variant = FluidVariant.of(fluid);
        return new FluidProps(FluidVariantAttributes.getTemperature(variant), FluidVariantAttributes.getLuminance(variant),
                null, FluidVariantAttributes.getViscosity(variant, Minecraft.getInstance().level),
                FluidVariantAttributes.isLighterThanAir(variant));
    }

    @Override
    public List<String[]> loadedMods() {
        List<String[]> out = new ArrayList<>();
        var required = FabricLoader.getInstance().getAllMods().stream().flatMap(m -> m.getMetadata().getDependencies().stream())
                .filter(d -> d.getKind() == ModDependency.Kind.DEPENDS).map(ModDependency::getModId).collect(Collectors.toSet());
        FabricLoader.getInstance().getAllMods().forEach(mod -> {
            var meta = mod.getMetadata();
            boolean loaderMod = meta.getType().equals("builtin") || meta.getId().equals("fabricloader");
            out.add(new String[] {meta.getId(), meta.getName(), meta.getVersion().getFriendlyString(),
                    Boolean.toString(loaderMod), Platform.disableable(loaderMod, required.contains(meta.getId())),
                    meta.getDependencies().stream().filter(d -> d.getKind().isPositive()) // not breaks or conflicts
                            .map(d -> d.getModId()).distinct().toList().toString()});
        });
        return out;
    }
}
