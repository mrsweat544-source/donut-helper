package sk.donuthelper;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;

import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

/** Config file: .minecraft/config/donuthelper.json */
public class Config {
    public record Donor(String name, String amount) {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donuthelper.json");

    public static String donorsUrl = "";
    /** Group 1 = sender name, group 2 = number, group 3 = suffix (k/m/b/t). */
    public static String payRegex = "(?i)([A-Za-z0-9_.]{3,16}) (?:has )?(?:paid|sent) you \\$?([0-9][0-9.,]*)\\s*([kmbt]?)\\b";
    public static volatile List<Donor> donors = new ArrayList<>();
    public static volatile String status = "";

    public static void load() {
        try {
            if (!Files.exists(FILE)) {
                JsonObject o = new JsonObject();
                o.addProperty("donorsUrl", "");
                o.addProperty("payRegex", payRegex);
                JsonArray arr = new JsonArray();
                JsonObject d = new JsonObject();
                d.addProperty("name", "ExamplePlayer");
                d.addProperty("amount", "$100");
                arr.add(d);
                o.add("donors", arr);
                Files.writeString(FILE, GSON.toJson(o));
            }
            JsonObject o = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            donorsUrl = o.has("donorsUrl") ? o.get("donorsUrl").getAsString() : "";
            if (o.has("payRegex")) payRegex = o.get("payRegex").getAsString();
            donors = parse(o.getAsJsonArray("donors"));
        } catch (Exception e) {
            status = "Config error: " + e.getMessage();
        }
    }

    private static List<Donor> parse(JsonArray arr) {
        List<Donor> list = new ArrayList<>();
        if (arr == null) return list;
        for (JsonElement el : arr) {
            JsonObject d = el.getAsJsonObject();
            list.add(new Donor(d.get("name").getAsString(),
                    d.has("amount") ? d.get("amount").getAsString() : ""));
        }
        return list;
    }

    /** If donorsUrl is set, downloads a JSON array [{"name":"..","amount":".."}] in the background. */
    public static void refreshDonors() {
        if (donorsUrl == null || donorsUrl.isBlank()) return;
        status = "Loading...";
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
                .sendAsync(HttpRequest.newBuilder(URI.create(donorsUrl))
                        .timeout(Duration.ofSeconds(8)).GET().build(),
                        HttpResponse.BodyHandlers.ofString())
                .thenAccept(r -> {
                    try {
                        donors = parse(JsonParser.parseString(r.body()).getAsJsonArray());
                        status = "";
                    } catch (Exception e) {
                        status = "Bad JSON from URL";
                    }
                })
                .exceptionally(e -> { status = "Download failed"; return null; });
    }
}
