package nve.arts.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import nve.arts.NveArts;
import nve.arts.law.Shape;

/** Tecla de moldeo: el cliente pide pasar a la siguiente forma. */
public record ShapePayload() implements CustomPacketPayload {
    public static final Type<ShapePayload> TYPE = new Type<>(NveArts.id("shape"));
    public static final StreamCodec<ByteBuf, ShapePayload> CODEC = StreamCodec.unit(new ShapePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToServer(TYPE, CODEC, ShapePayload::handle);
    }

    private static void handle(ShapePayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                Shape s = Shape.cycle(sp);
                sp.displayClientMessage(Component.translatable("nve_arts.msg.shape", s.label()), true);
            }
        });
    }
}
