package vaultodds;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.HashMap;
import java.util.Map;

/** Colours (RGB) and decoration for each mob. */
record Theme(int back, int accent, int extra, String motif) {
    private static final Map<String, Theme> ALL = new HashMap<>();

    static {
        // mob:background:border:decoration colour:decoration
        String list = """
            creeper:101410:3FBF3F:000000:spots iron_golem:E4E4E0:8F9092:D83030:vines
            copper_golem:7A3E28:E8875A:4FB89A:spots snow_golem:F2FAFF:8FC8E8:E8831C:snow
            zombie:14301C:4C8A3C:2FB5B5:spots husk:3A2E18:C2A568:7A6434:sand
            drowned:0C2A30:3FA89A:9FE8E0:bubbles zombie_villager:1C2A14:6FA04C:8A6A4A:spots
            skeleton:2A2A2C:C8C8C8:F0F0E8:bones stray:1E2C32:9FBFC8:E8F8FF:snow
            bogged:222A18:8A9A58:D05050:vines parched:332A1C:CDB98A:F0E4C0:sand
            wither_skeleton:0C0C0C:4A4A4A:8A8A8A:bones wither:0A0A0E:3A3A48:7088D8:bones
            spider:181210:5A4438:D82020:web cave_spider:08222A:1C7080:D82020:web
            enderman:0A0610:B050F0:E8A8FF:stars endermite:180C22:7A48A8:C890F0:stars
            ender_dragon:08060C:A040E0:E080FF:stars shulker:2A1A30:976A97:F4F0B0:spots
            phantom:141A38:5468A8:80FF40:feathers blaze:2E1600:F0A810:FFE040:flames
            ghast:E8E8E8:9A9A9A:D84040:drip happy_ghast:F0F0F4:7AB8E0:FFB0C8:hearts
            magma_cube:1E0A04:D8501C:FFD030:flames strider:30100E:B8403C:5A4A50:flames
            piglin:1C1418:F5C842:E8A0A0:spots zombified_piglin:2A1E18:E89090:6FA04C:spots
            hoglin:2E1A14:C87860:E8D8A0:stripes zoglin:30181C:D88890:6FA04C:stripes
            slime:183018:70D050:B0F090:drip witch:1A1028:5A3A8A:50C050:stars
            guardian:123038:5A9A90:E87830:bubbles elder_guardian:2A2A28:C0B8A0:8A5AA0:bubbles
            squid:0C1A30:3A5A88:101828:bubbles glow_squid:06242A:20C8B0:B0FFF0:stars
            cod:2A2418:C0A068:E8D8B0:bubbles salmon:2A1414:B84840:587860:bubbles
            tropical_fish:2A1C08:F08020:FFFFFF:bubbles pufferfish:2A2604:E8C020:58B0D8:bubbles
            dolphin:142634:90B0C8:E8F4FF:bubbles turtle:122410:4CAF50:C8E0A0:shell
            axolotl:3A1C28:F8A8C8:E06090:hearts frog:241C08:D08038:80C050:spots
            tadpole:201810:806040:A08868:bubbles nautilus:2A1C18:D0A890:F0E0D0:bubbles
            cow:24180E:6A4A30:F0F0F0:grass mooshroom:30080A:C02020:F0F0F0:spots
            pig:3A2024:F0A0A8:C86878:grass sheep:E8E4DC:B8B0A0:FFFFFF:wool
            chicken:F4F4EC:D0D0C8:D83028:feathers rabbit:2C2014:B89868:F0E8D8:paws
            goat:D8D0C0:8A8070:B8A888:stripes horse:2A1808:A06830:E0C090:grass
            donkey:241E18:8A7868:C8B8A8:grass mule:221408:7A4E30:C0A080:grass
            skeleton_horse:282C28:B8C0B0:F0F0E8:bones zombie_horse:14281A:4E8A58:90C890:spots
            camel:30220C:D8A850:8A5A28:sand camel_husk:2C2414:A89060:6A5A38:sand
            llama:2C2418:D8C8A0:B04030:stripes trader_llama:14243A:4068A8:D0B040:stripes
            cat:1E1A16:C89850:80D860:paws ocelot:2C2008:E0B040:4A3018:paws
            wolf:D8D8D8:8A8A8A:B83030:paws fox:30140A:E87828:F8F0E8:paws
            panda:ECECEC:202020:4CA840:vines polar_bear:EEF4F8:A8C0D0:FFFFFF:snow
            bee:241C04:F0C020:181008:honey parrot:200808:E02818:2870E0:feathers
            bat:141008:5A4830:8A7050:stars armadillo:2C1C18:B87868:E0B0A0:stripes
            sniffer:2A0C08:B83828:58A050:vines allay:102A40:60D0F8:D0F8FF:hearts
            villager:2A1C12:A07050:30B050:vines wandering_trader:10203A:3858A8:D83030:stripes
            pillager:1A1E20:6A7478:A04030:stripes vindicator:1C2022:586868:A8B0B0:stripes
            evoker:14141A:4A4A58:D8B040:stars ravager:201C1A:6A625C:C8B890:stripes
            vex:1C2834:90B0C8:E8F0FF:stars silverfish:222426:8A9094:C0C8CC:spots
            warden:04161C:108A90:30F0E0:stars breeze:1A2038:9AB0F0:E0E8FF:drip
            creaking:181412:6A5A50:FF8820:vines sulfur_cube:2A2804:D8D030:FFF880:drip
            zombie_nautilus:14241C:5A8A6A:E8A0A0:bubbles illusioner:101C30:3A5A98:C8D0F0:stars
            giant:14301C:4C8A3C:2FB5B5:spots
            """;
        for (String entry : list.trim().split("\\s+")) {
            String[] p = entry.split(":");
            ALL.put(p[0], new Theme(Integer.parseInt(p[1], 16), Integer.parseInt(p[2], 16),
                    Integer.parseInt(p[3], 16), p[4]));
        }
    }

    static Theme of(String path) {
        if (path.equals("vault")) return new Theme(0x2A1606, 0xF2A33A, 0xFFE0A0, "stars");
        if (path.equals("ominous_vault")) return new Theme(0x071C24, 0x5FD7E8, 0xD0FAFF, "stars");
        if (path.contains("gold") || path.equals("gilded_blackstone")) return new Theme(0x1C1418, 0xF5C842, 0xFFE45C, "stars");
        if (path.contains("leaves")) return new Theme(0x0E1C0A, 0x7CB342, 0xD83030, "vines");
        if (path.contains("gravel")) return new Theme(0x242222, 0x8A8480, 0x55504C, "spots");
        return ALL.getOrDefault(path, new Theme(0x1C1A18, 0x9A8A70, 0xC8B890, "spots"));
    }

    boolean light() {
        return ((back >> 16 & 255) + (back >> 8 & 255) + (back & 255)) / 3 > 140;
    }

    private static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int rgb) {
        g.fill(x, y, x + w, y + h, 0xE0000000 | rgb);
    }

    /** Draws around the edges of a w by h panel so the odds stay readable. */
    void decorate(GuiGraphicsExtractor g, int w, int h) {
        switch (motif) {
            case "vines" -> {
                for (int y = 0; y < h; y += 3) {
                    int bend = y / 3 % 4 < 2 ? 0 : 2;
                    box(g, -3 + bend, y, 2, 3, 0x3F8F2C);
                    box(g, w - 1 + bend, y, 2, 3, 0x3F8F2C);
                    if (y % 12 == 0) {
                        box(g, -6 + bend, y, 3, 2, 0x5CB038);
                        box(g, w + 1 + bend, y, 3, 2, 0x5CB038);
                    }
                }
                for (int x = 0; x < w; x += 4) box(g, x, x / 4 % 2 == 0 ? -2 : -1, 4, 2, 0x3F8F2C);
                flower(g, 2, -2);
                flower(g, w - 3, -2);
                flower(g, w / 4, -1);
                flower(g, -2, h - 8);
                flower(g, w, h / 2);
            }
            case "spots" -> {
                for (int i = 0; i < 6; i++) {
                    box(g, i * w / 6 + 3, -2, 4, 4, extra);
                    box(g, i * w / 6 + 9, h - 2, 3, 3, extra);
                }
            }
            case "flames" -> {
                for (int x = 2; x < w - 4; x += 8) {
                    int tall = 3 + (int) ((System.nanoTime() / 120_000_000 + x * 7) % 5);
                    box(g, x, h - 1, 5, 2, accent);
                    box(g, x + 1, h + 1, 3, tall, accent);
                    box(g, x + 2, h + 1, 1, tall + 2, extra);
                }
            }
            case "bubbles" -> {
                for (int i = 0; i < 5; i++) {
                    int rise = (int) ((System.nanoTime() / 80_000_000 + i * 13) % Math.max(1, h));
                    int x = i % 2 == 0 ? -7 : w + 2;
                    box(g, x + 1, h - rise, 3, 1, extra);
                    box(g, x + 1, h - rise + 4, 3, 1, extra);
                    box(g, x, h - rise + 1, 1, 3, extra);
                    box(g, x + 4, h - rise + 1, 1, 3, extra);
                }
            }
            case "bones" -> {
                for (int x : new int[]{-4, w - 10}) {
                    box(g, x + 2, -1, 10, 2, extra);
                    for (int end : new int[]{x, x + 11}) {
                        box(g, end, -3, 3, 3, extra);
                        box(g, end, 0, 3, 3, extra);
                    }
                }
            }
            case "stars" -> {
                for (int i = 0; i < 8; i++) {
                    if ((System.nanoTime() / 250_000_000 + i) % 4 == 0) continue;
                    int x = i % 2 == 0 ? -5 : w + 4, y = i * h / 8 + 3;
                    box(g, x - 2, y, 5, 1, extra);
                    box(g, x, y - 2, 1, 5, extra);
                }
            }
            case "web" -> {
                for (int i = 0; i < 12; i++) {
                    for (int x : new int[]{i - 3, w + 2 - i}) box(g, x, i - 3, 1, 1, 0xD8D8D8);
                    box(g, i - 3, 4, 1, 1, 0xD8D8D8);
                    box(g, w + 2 - i, 4, 1, 1, 0xD8D8D8);
                }
                box(g, w - 14, -3, 3, 3, extra);
            }
            case "drip" -> {
                for (int x = 4; x < w - 4; x += 11) {
                    box(g, x, 2, 3, 2 + x % 5, extra);
                    box(g, x - 1, -1, 5, 3, extra);
                }
            }
            case "wool" -> {
                for (int x = -2; x < w - 3; x += 6) {
                    box(g, x, -4, 6, 5, extra);
                    box(g, x, h - 1, 6, 5, extra);
                }
            }
            case "shell" -> {
                for (int x = 2; x < w - 9; x += 11) {
                    box(g, x + 2, -4, 5, 1, extra);
                    box(g, x + 1, -3, 7, 1, accent);
                    box(g, x, -2, 9, 2, accent);
                    box(g, x + 3, -3, 3, 2, extra);
                }
                for (int x = 0; x < w; x += 6) box(g, x, h + 1 + (x / 6) % 2, 6, 2, 0x58B8E0);
            }
            case "feathers" -> {
                for (int i = 0; i < 6; i++) {
                    int fall = (int) ((System.nanoTime() / 90_000_000 + i * 17) % (h + 1));
                    int x = (i % 2 == 0 ? -9 : w + 4) + (fall / 6) % 3;
                    for (int k = 0; k < 4; k++) box(g, x + k, fall - k, 2, 2, extra);
                }
            }
            case "paws" -> {
                for (int i = 0; i < 4; i++) {
                    int x = i % 2 == 0 ? -10 : w + 4, y = i * h / 4 + 4;
                    box(g, x + 1, y + 3, 4, 3, extra);
                    for (int toe = 0; toe < 3; toe++) box(g, x + toe * 2, y + (toe == 1 ? 0 : 1), 2, 2, extra);
                }
            }
            case "grass" -> {
                for (int x = 0; x < w; x += 3) {
                    int tall = 2 + (x * 7) % 5;
                    box(g, x, h + 7 - tall, 2, tall, 0x5CA838);
                }
                box(g, 0, h + 7, w, 2, 0x8A5A34);
                flower(g, 8, h + 2);
                flower(g, w - 9, h + 2);
            }
            case "honey" -> {
                for (int x = 0; x < w - 6; x += 8) {
                    box(g, x + 1, -5, 4, 1, accent);
                    box(g, x, -4, 6, 3, accent);
                    box(g, x + 2, -3, 2, 1, extra);
                    box(g, x + 2, h, 2, 2 + (x * 3) % 6, accent);
                }
            }
            case "snow" -> {
                for (int i = 0; i < 10; i++) {
                    int fall = (int) ((System.nanoTime() / 100_000_000 + i * 11) % (h + 1));
                    box(g, i % 2 == 0 ? -4 - i % 3 * 3 : w + 2 + i % 3 * 3, fall, 2, 2, 0xFFFFFF);
                }
                for (int x = 0; x < w; x += 7) box(g, x, -3, 7, 2 + x % 2, 0xF4FAFF);
            }
            case "hearts" -> {
                for (int i = 0; i < 4; i++) {
                    int rise = (int) ((System.nanoTime() / 110_000_000 + i * 19) % (h + 1));
                    int x = i % 2 == 0 ? -10 : w + 4, y = h - rise;
                    box(g, x, y, 3, 3, extra);
                    box(g, x + 4, y, 3, 3, extra);
                    box(g, x + 1, y + 2, 5, 2, extra);
                    box(g, x + 3, y + 4, 1, 2, extra);
                }
            }
            case "sand" -> {
                for (int x = 0; x < w; x += 4) {
                    int tall = 2 + (x / 4) % 3;
                    box(g, x, h + 5 - tall, 4, tall, accent);
                }
                for (int i = 0; i < 8; i++) {
                    int drift = (int) ((System.nanoTime() / 40_000_000 + i * 29) % (w + 1));
                    box(g, drift, -3 - i % 3 * 2, 2, 1, extra);
                }
            }
            default -> {
                for (int x = 3; x < w - 6; x += 12) {
                    box(g, x, -2, 6, 3, extra);
                    box(g, x + 6, h - 1, 6, 3, extra);
                }
            }
        }
    }

    private void flower(GuiGraphicsExtractor g, int x, int y) {
        box(g, x - 3, y - 1, 7, 3, extra);
        box(g, x - 1, y - 3, 3, 7, extra);
        box(g, x - 1, y - 1, 3, 3, 0xF8D030);
    }
}
