package com.veinbreak;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

public class VeinMiner {
    private static final Set<UUID> HELD = new HashSet<>();
    /** Evita que cada bloco quebrado pelo mod inicie outra busca. */
    private static final Set<UUID> MINING = new HashSet<>();

    static void setHeld(UUID id, boolean held) {
        if (held) HELD.add(id);
        else HELD.remove(id);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HELD.remove(event.getEntity().getUUID());
    }

    // LOWEST: roda depois dos mods de protecao; se cancelarem, nada acontece.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        UUID id = player.getUUID();
        if (!HELD.contains(id) || MINING.contains(id)) return;

        BlockState origin = event.getState();
        if (!canMine(player, level, event.getPos(), origin)) return;

        MINING.add(id);
        try {
            mine(player, level, event.getPos().immutable(), origin.getBlock());
        } finally {
            MINING.remove(id);
        }
    }

    private static boolean canMine(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir()) return false;
        if (player.hasInfiniteMaterials()) return true;
        return state.getDestroySpeed(level, pos) >= 0 && state.canHarvestBlock(level, pos, player);
    }

    /** Busca em largura pelos blocos iguais, incluindo as diagonais. */
    private static void mine(ServerPlayer player, ServerLevel level, BlockPos start, Block target) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        int max = VeinBreak.MAX_BLOCKS.get();
        int broken = 1; // o bloco original conta
        boolean hadTool = player.getMainHandItem().isDamageableItem();

        while (!queue.isEmpty() && broken < max) {
            BlockPos center = queue.poll();
            for (BlockPos next : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                if (broken >= max) return;
                BlockPos pos = next.immutable();
                if (!seen.add(pos) || !level.isLoaded(pos)) continue;

                BlockState state = level.getBlockState(pos);
                if (state.getBlock() != target || !canMine(player, level, pos, state)) continue;

                // Reserva durabilidade para o bloco original, que quebra depois.
                ItemStack tool = player.getMainHandItem();
                if (hadTool && !player.hasInfiniteMaterials()) {
                    if (tool.isEmpty()) return;
                    if (VeinBreak.KEEP_TOOL.get() && tool.getMaxDamage() - tool.getDamageValue() <= 3) return;
                }

                // destroyBlock cuida de drops, encantamentos, XP, durabilidade e protecoes.
                if (player.gameMode.destroyBlock(pos)) {
                    broken++;
                    queue.add(pos);
                }
            }
        }
    }
}
