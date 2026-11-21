package io.github.lijinhong11.supermines.task;

import io.github.lijinhong11.mittellib.message.MessageReplacement;
import io.github.lijinhong11.mittellib.utils.StringUtils;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Mine;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

class MineResetWarningTask extends AbstractTask {
    private final Mine mine;
    private final int second;

    MineResetWarningTask(Mine mine, int second) {
        this.mine = mine;
        this.second = second;
    }

    @Override
    public void run(ScheduledTask ScheduledTask) {
        MessageReplacement mineName = MessageReplacement.replace("%mine%", mine.getRawDisplayName());
        for (Player p : Bukkit.getOnlinePlayers()) {
            String countdown = StringUtils.formatCountdown(second);
            p.getScheduler()
                    .run(
                            SuperMines.getInstance(),
                            t -> {
                                if (mine.getMessageBroadcastMode()
                                        .shouldSend(mine.getWorld().equals(p.getWorld()), mine.isPlayerInMine(p))) {
                                    Component customWarningMessage = mine.getCustomWarningMessage(second);
                                    if (customWarningMessage != null) {
                                        Component parsed = customWarningMessage
                                                .replaceText(b ->
                                                        b.matchLiteral("%time%").replacement(countdown))
                                                .replaceText(b -> b.matchLiteral("%displayName%")
                                                        .replacement(mine.getDisplayName()));
                                        p.sendMessage(parsed);
                                    } else {
                                        SuperMines.getInstance()
                                                .getLanguageManager()
                                                .sendMessage(
                                                        p,
                                                        "mine.reset_warning",
                                                        mineName,
                                                        MessageReplacement.replace("%time%", countdown));
                                    }
                                }
                            },
                            null);
        }
    }
}
