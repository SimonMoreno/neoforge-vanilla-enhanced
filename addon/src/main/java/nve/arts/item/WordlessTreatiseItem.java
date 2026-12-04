package nve.arts.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import nve.arts.law.Knowledge;

import java.util.List;

/**
 * "Sobre el lanzamiento sin palabras": el ensayo que enseñó a la academia que el encantamiento es una muleta.
 * Quien lo estudia puede lanzar en silencio desde Intermedio (en vez de Avanzado) en todas las escuelas.
 */
public class WordlessTreatiseItem extends Item {
    public WordlessTreatiseItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            var t = Knowledge.arts(player);
            if (t.getBoolean("wordless")) {
                player.displayClientMessage(Component.translatable("nve_arts.msg.wordless_known").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(stack);
            }
            t.putBoolean("wordless", true);
            player.sendSystemMessage(Component.translatable("nve_arts.msg.wordless_learned").withStyle(ChatFormatting.GOLD));
            level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1f, 0.8f);
            if (!player.isCreative()) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.nve_arts.wordless_treatise.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tip.add(Component.translatable("item.nve_arts.wordless_treatise.tip").withStyle(ChatFormatting.DARK_AQUA));
    }
}
