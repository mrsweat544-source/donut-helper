package sk.donuthelper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.*;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;

import java.util.regex.*;

/** Reads the player's money from the server scoreboard (sidebar), e.g. "Money $1.5M". */
public class MoneyReader {
    private static final Pattern P = Pattern.compile("(?i)money\\D{0,6}?([0-9][0-9.,]*)\\s*([kmbt]?)");

    /** @return money, or -1 when not found. */
    public static double read() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return -1;
        Scoreboard sb = mc.world.getScoreboard();
        ScoreboardObjective obj = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        if (obj == null) return -1;
        for (ScoreboardEntry e : sb.getScoreboardEntries(obj)) {
            Team team = sb.getScoreHolderTeam(e.owner());
            String line = Team.decorateName(team, e.name()).getString()
                    .replaceAll("§.", "").replace("\u00a0", " ");
            Matcher m = P.matcher(line);
            if (m.find()) {
                try { return Money.parse(m.group(1), m.group(2)); }
                catch (NumberFormatException ignored) {}
            }
        }
        return -1;
    }
}
