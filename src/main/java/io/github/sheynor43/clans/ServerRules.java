package io.github.sheynor43.clans;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Процент спящих для пропуска ночи (замена SleepVote из 1-го сезона).
 * Закрытие Ада/Энда и запрет элитр теперь в моде WorldToggle, перегрев — в NetherOverheat.
 */
public final class ServerRules {
    private ServerRules() {}

    public static void onServerStarted(MinecraftServer server) {
        int percent = ClanConfig.SLEEP_PERCENTAGE.getAsInt();
        if (percent >= 0) {
            server.getGameRules().set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, percent, server);
        }
    }
}
