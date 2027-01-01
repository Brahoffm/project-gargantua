package com.daworld.nexus;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** A window that talks to the server by our own messages. */
public interface Desk {
    void act(ServerPlayer p, String what, CompoundTag t);
    void shown(String what, CompoundTag t);
}
