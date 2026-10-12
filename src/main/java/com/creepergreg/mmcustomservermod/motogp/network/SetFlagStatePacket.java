package com.creepergreg.mmcustomservermod.motogp.network;

import com.creepergreg.mmcustomservermod.motogp.tileentity.FlagPanelTileEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class SetFlagStatePacket {

    private final BlockPos pos;
    private final FlagPanelTileEntity.FlagState state;

    public SetFlagStatePacket(
            BlockPos pos,
            FlagPanelTileEntity.FlagState state
    ) {

        this.pos = pos;
        this.state = state;
    }

    public static void encode(
            SetFlagStatePacket msg,
            PacketBuffer buf
    ) {

        buf.writeBlockPos(
                msg.pos
        );

        buf.writeEnum(
                msg.state
        );
    }

    public static SetFlagStatePacket decode(
            PacketBuffer buf
    ) {

        BlockPos pos =
                buf.readBlockPos();

        FlagPanelTileEntity.FlagState state =
                buf.readEnum(
                        FlagPanelTileEntity.FlagState.class
                );

        return new SetFlagStatePacket(
                pos,
                state
        );
    }

    public static void handle(
            SetFlagStatePacket msg,
            Supplier<NetworkEvent.Context> ctx
    ) {

        NetworkEvent.Context context =
                ctx.get();

        context.enqueueWork(() -> {

            if (context.getSender() == null) {
                return;
            }

            TileEntity tile =
                    context.getSender()
                            .level
                            .getBlockEntity(
                                    msg.pos
                            );

            if (tile instanceof FlagPanelTileEntity) {

                FlagPanelTileEntity flagPanel =
                        (FlagPanelTileEntity) tile;

                flagPanel.setFlagState(
                        msg.state
                );
            }
        });

        context.setPacketHandled(true);
    }
}