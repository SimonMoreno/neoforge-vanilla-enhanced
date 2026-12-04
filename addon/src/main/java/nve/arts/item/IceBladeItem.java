package nve.arts.item;

import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/** Hoja de Hielo: espada conjurada que se derrite con el tiempo (y enseguida en el Nether). */
public class IceBladeItem extends SwordItem {
    public IceBladeItem(Properties p) {
        super(Tiers.IRON, p);
    }

    public static IceBladeItem create() {
        return new IceBladeItem(new Item.Properties().stacksTo(1).attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.2f)));
    }

    public static ItemStack conjure(Level level, int lifeTicks) {
        ItemStack s = new ItemStack(nve.arts.registry.ArtsRegistries.ICE_BLADE.get());
        CompoundTag t = new CompoundTag();
        t.putLong("nve_melts_at", level.getGameTime() + lifeTicks);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }

    private static long meltsAt(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : d.copyTag().getLong("nve_melts_at");
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || level.getGameTime() % 20 != 0) return;
        if (level.getGameTime() >= meltsAt(stack) || level.dimensionType().ultraWarm()) {
            level.playSound(null, entity.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6f, 1.4f);
            stack.setCount(0);
        }
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Utils.addFreezeTicks(target, 60);
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.nve_arts.ice_blade.tip").withStyle(net.minecraft.ChatFormatting.AQUA));
    }
}
