package vaultodds;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VaultOdds implements ClientModInitializer {
    private record Row(String item, double chance) {}

    private static final int CELL = 28, CELL_HEIGHT = 32, PER_ROW = 9, HEADER = 18;
    private static final float OPEN_SECONDS = 0.3f, CLOSE_SECONDS = 0.18f;
    private record Theme(int back, int border, int title, int slot, int number) {}
    private static final Theme VAULT = new Theme(0xB02A1606, 0xC0F2A33A, 0xFFFFB84D, 0x50C87533, 0xFFFFE0A0);
    private static final Theme OMINOUS = new Theme(0xB0071C24, 0xC05FD7E8, 0xFF8AF0FF, 0x503A8FA0, 0xFFD0FAFF);
    private static final Theme PIGLIN = new Theme(0xC01C1418, 0xE0F5C842, 0xFFFFD84A, 0x60B8860B, 0xFFFFE45C);
    private static final Theme NETHER = new Theme(0xB0260808, 0xC0C8402C, 0xFFFF7A55, 0x508B2A1C, 0xFFFFC0A0);
    private static final Theme END = new Theme(0xB0140A22, 0xC0C28CFF, 0xFFE0C0FF, 0x506A3FA0, 0xFFF5F5B8);
    private static final Theme WATER = new Theme(0xB0061A30, 0xC04AA8E0, 0xFF9CDCFF, 0x50276A9C, 0xFFD6F2FF);
    private static final Theme NATURE = new Theme(0xB00E1C0A, 0xC07CB342, 0xFFB5E86C, 0x50557A2E, 0xFFFFFF9A);

    private final Map<String, List<Row>> cache = new HashMap<>();
    private List<Row> shown = List.of();   // these are remembered so the panel can finish closing
    private Theme theme = VAULT;
    private String title = "";
    private Vec3 anchor;
    private float progress;    // 0 = hidden, 1 = fully open
    private long last = System.nanoTime();

    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("vaultodds", "panel"), this::render);
    }

    private void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float seconds = Math.min((now - last) / 1_000_000_000f, 0.05f);
        last = now;
        if (mc.level == null || mc.player == null) {
            progress = 0;
            return;
        }

        float partial = delta.getGameTimeDeltaPartialTick(false);
        boolean looking = false;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(hit.getBlockPos());
            boolean vault = state.is(Blocks.VAULT);
            String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            boolean ominous = vault && state.getValue(VaultBlock.OMINOUS);
            String table = vault
                    ? "minecraft:chests/trial_chambers/reward" + (ominous ? "_ominous" : "")
                    : "minecraft:blocks/" + path;
            List<Row> rows = rows(table, !vault);
            if (!rows.isEmpty()) {
                looking = true;
                shown = rows;
                theme = vault ? (ominous ? OMINOUS : VAULT) : themeFor(mc, path);
                title = ominous ? "Ominous Vault" : state.getBlock().getName().getString();
                anchor = new Vec3(hit.getBlockPos().getX() + 0.5, hit.getBlockPos().getY() + 1.2,
                        hit.getBlockPos().getZ() + 0.5);
            }
        } else if (mc.hitResult instanceof EntityHitResult hit) {
            Entity entity = hit.getEntity();
            String path = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
            boolean barter = path.equals("piglin");
            List<Row> rows = rows(barter ? "minecraft:gameplay/piglin_bartering" : "minecraft:entities/" + path, false);
            if (!rows.isEmpty()) {
                looking = true;
                shown = rows;
                theme = themeFor(mc, path);
                title = barter ? "Piglin bartering" : entity.getType().getDescription().getString();
                anchor = entity.getPosition(partial).add(0, entity.getBbHeight() + 0.3, 0);
            }
        }
        progress = looking
                ? Math.min(1, progress + seconds / OPEN_SECONDS)
                : Math.max(0, progress - seconds / CLOSE_SECONDS);
        if (progress <= 0 || anchor == null || !mc.options.getCameraType().isFirstPerson()) return;

        // Where is the point above the vault on the screen?
        Vec3 offset = anchor.subtract(mc.player.getEyePosition(partial));
        Vec3 forward = mc.player.getViewVector(partial);
        double yaw = Math.toRadians(mc.player.getViewYRot(partial));
        Vec3 side = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = side.cross(forward);
        double depth = offset.dot(forward);
        if (depth < 0.1) return;
        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        float screenX = (float) (g.guiWidth() / 2.0 + offset.dot(side) / depth * focal);
        float screenY = (float) (g.guiHeight() / 2.0 - offset.dot(up) / depth * focal);

        List<Row> rows = shown;
        int columns = Math.max(4, Math.min(PER_ROW, rows.size()));
        int lines = Math.max(1, (rows.size() + PER_ROW - 1) / PER_ROW);
        int width = columns * CELL + 8;
        int height = HEADER + lines * CELL_HEIGHT + 4;

        // Smaller when further away, and never too big for the screen.
        float size = (float) Math.max(0.55, Math.min(1, 3 / depth));
        size = Math.min(size, Math.min((g.guiWidth() - 8f) / width, g.guiHeight() * 0.42f / height));
        float t = progress - 1;
        float pop = looking ? 1 + 2.7f * t * t * t + 1.7f * t * t : progress * progress;

        // Keep it on screen, then bob gently like a dropped item.
        screenX = Math.max(width * size / 2 + 4, Math.min(g.guiWidth() - width * size / 2 - 4, screenX));
        screenY = Math.max(height * size + 4, Math.min(g.guiHeight() - 4, screenY));
        screenY += (float) Math.sin(now / 350_000_000.0) * 1.5f;

        g.pose().pushMatrix();
        g.pose().translate(screenX, screenY);
        g.pose().scale(size * pop, size * pop);
        g.pose().translate(-width / 2f, -height - 6);   // grow up out of the vault
        draw(g, mc.font, rows, width, height);
        g.pose().popMatrix();
    }

    private void draw(GuiGraphicsExtractor g, Font font, List<Row> rows, int width, int height) {
        int back = theme.back();
        int accent = theme.border();

        // Item-tooltip shape: clipped corners with a coloured inner border
        g.fill(1, 0, width - 1, height, back);
        g.fill(0, 1, 1, height - 1, back);
        g.fill(width - 1, 1, width, height - 1, back);
        g.fill(1, 1, width - 1, 2, accent);
        g.fill(1, height - 2, width - 1, height - 1, accent);
        g.fill(1, 2, 2, height - 2, accent);
        g.fill(width - 2, 2, width - 1, height - 2, accent);
        // Pixel arrow pointing down at the vault
        for (int i = 0; i < 4; i++) {
            g.fill(width / 2 - 4 + i, height + i, width / 2 + 4 - i, height + i + 1, accent);
        }

        String heading = font.plainSubstrByWidth(title, width - 8);
        g.text(font, heading, (width - font.width(heading)) / 2, 6, theme.title(), true);

        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int inRow = Math.min(PER_ROW, rows.size() - i / PER_ROW * PER_ROW);
            int x = (width - inRow * CELL) / 2 + (i % PER_ROW) * CELL;   // centre short rows
            int y = HEADER + (i / PER_ROW) * CELL_HEIGHT;

            g.fill(x + 4, y, x + 24, y + 20, theme.slot());
            g.fill(x + 5, y + 1, x + 23, y + 19, 0x60000000);
            g.item(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(row.item()))), x + 6, y + 2);

            String percent = row.chance() < 0.1
                    ? String.format("%.1f%%", row.chance() * 100)
                    : String.format("%.0f%%", row.chance() * 100);
            g.text(font, percent, x + (CELL - font.width(percent)) / 2, y + 22, theme.number(), true);
        }
    }

    private static Theme themeFor(Minecraft mc, String path) {
        if (path.contains("piglin") || path.contains("gold") || path.equals("gilded_blackstone")) return PIGLIN;
        if (path.contains("guardian") || path.contains("squid") || path.contains("drowned")
                || path.equals("cod") || path.equals("salmon") || path.contains("fish")) return WATER;
        if (mc.level.dimension() == Level.NETHER) return NETHER;
        if (mc.level.dimension() == Level.END) return END;
        return NATURE;
    }

    /** Empty means: show no panel. Blocks only get one when something is actually down to chance. */
    private List<Row> rows(String table, boolean block) {
        return cache.computeIfAbsent(table, id -> {
            try {
                LootOdds odds = new LootOdds();
                List<Row> rows = odds.of(id).entrySet().stream()
                        .map(e -> new Row(e.getKey(), e.getValue()))
                        .sorted((a, b) -> Double.compare(b.chance(), a.chance()))
                        .toList();
                if (block && (odds.unsure || rows.stream().allMatch(r -> r.chance() > 0.999))) return List.of();
                return rows;
            } catch (Exception e) {
                System.err.println("[Vault Odds] " + id + ": " + e);
                return List.of();
            }
        });
    }
}
