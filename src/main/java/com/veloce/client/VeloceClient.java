package com.veloce.client;

import com.google.gson.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.*;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;

public class VeloceClient implements ClientModInitializer {
    public static class Cfg {
        public boolean customSky = true, fullbright = false, noHurtCam = false, showHud = true, showKeys = true, ultraFps = false;
        public int skyIndex = 0, hudX = 10, hudY = 10, keysX = 10, keysY = 45;
    }
    public static Cfg CFG = new Cfg();
    public static final int[] SKY_COLORS = {0x7326D9, 0xFF2A85, 0x0B0C10, 0xB81D24, 0x1ABC9C, 0x2980B9, 0xF39C12, 0x8E44AD};
    public static final String[] SKY_NAMES = {"Неон фиолет", "Киберпанк", "Космос", "Закат", "Мята", "Океан", "Золото", "Ультрафиолет"};
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("veloce_full.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static KeyBinding key;

    @Override
    public void onInitializeClient() {
        try { if (Files.exists(PATH)) CFG = GSON.fromJson(Files.readString(PATH), Cfg.class); } catch (Exception ignored) {}
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding("Меню Veloce", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Veloce Client"));
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            while (key.wasPressed()) c.setScreen(new VeloceGui());
            if (CFG.fullbright && c.options != null) c.options.getGamma().setValue(15.0);
        });
        HudRenderCallback.EVENT.register((ctx, t) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            if (CFG.showHud) {
                String s = String.format("§d§lVELOCE §7| §fFPS: §a%d §7| §fXYZ: §b%d, %d, %d", mc.getCurrentFps(), (int)mc.player.getX(), (int)mc.player.getY(), (int)mc.player.getZ());
                ctx.fill(CFG.hudX - 4, CFG.hudY - 4, CFG.hudX + mc.textRenderer.getWidth(s) + 6, CFG.hudY + 12, 0x90000000);
                ctx.drawTextWithShadow(mc.textRenderer, s, CFG.hudX, CFG.hudY, 0xFFFFFF);
            }
            if (CFG.showKeys) {
                drawK(ctx, mc, "W", CFG.keysX + 22, CFG.keysY, mc.options.forwardKey.isPressed());
                drawK(ctx, mc, "A", CFG.keysX, CFG.keysY + 22, mc.options.leftKey.isPressed());
                drawK(ctx, mc, "S", CFG.keysX + 22, CFG.keysY + 22, mc.options.backKey.isPressed());
                drawK(ctx, mc, "D", CFG.keysX + 44, CFG.keysY + 22, mc.options.rightKey.isPressed());
            }
        });
    }

    private void drawK(DrawContext ctx, MinecraftClient mc, String l, int x, int y, boolean p) {
        ctx.fill(x, y, x + 20, y + 20, p ? 0xFF8A2BE2 : 0x90000000);
        ctx.drawTextWithShadow(mc.textRenderer, l, x + 7, y + 6, 0xFFFFFF);
    }

    public static void save() { try { Files.writeString(PATH, GSON.toJson(CFG)); } catch (Exception ignored) {} }

    public static class VeloceGui extends Screen {
        private int drag = -1;
        protected VeloceGui() { super(Text.literal("VELOCE")); }

        @Override
        protected void init() {
            int cx = this.width / 2, y = this.height / 2 - 80;
            addB(cx, y, "Небо: " + (CFG.customSky ? "§aВКЛ" : "§cВЫКЛ"), () -> CFG.customSky = !CFG.customSky);
            addB(cx, y + 24, "Цвет неба: §d" + SKY_NAMES[CFG.skyIndex], () -> CFG.skyIndex = (CFG.skyIndex + 1) % SKY_COLORS.length);
            addB(cx, y + 48, "Fullbright (Светло): " + (CFG.fullbright ? "§aВКЛ" : "§cВЫКЛ"), () -> CFG.fullbright = !CFG.fullbright);
            addB(cx, y + 72, "NoHurtCam (Без тряски): " + (CFG.noHurtCam ? "§aВКЛ" : "§cВЫКЛ"), () -> CFG.noHurtCam = !CFG.noHurtCam);
            addB(cx, y + 96, "HUD (FPS/XYZ): " + (CFG.showHud ? "§aВКЛ" : "§cВЫКЛ"), () -> CFG.showHud = !CFG.showHud);
            addB(cx, y + 120, "Keystrokes (WASD): " + (CFG.showKeys ? "§aВКЛ" : "§cВЫКЛ"), () -> CFG.showKeys = !CFG.showKeys);
            addB(cx, y + 144, "Ultra FPS: " + (CFG.ultraFps ? "§aВКЛ" : "§cВЫКЛ"), () -> {
                CFG.ultraFps = !CFG.ultraFps;
                MinecraftClient mc = MinecraftClient.getInstance();
                mc.options.getViewDistance().setValue(CFG.ultraFps ? 6 : 12);
                mc.options.getParticles().setValue(CFG.ultraFps ? ParticlesMode.MINIMAL : ParticlesMode.ALL);
            });
        }

        private void addB(int cx, int y, String t, Runnable r) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal(t), b -> { r.run(); save(); this.clearAndInit(); }).dimensions(cx - 110, y, 220, 20).build());
        }

        @Override
        public boolean mouseClicked(double mx, double my, int b) {
            if (b == 0) {
                if (Math.abs(mx - CFG.hudX) < 90 && Math.abs(my - CFG.hudY) < 20) drag = 0;
                else if (Math.abs(mx - CFG.keysX) < 65 && Math.abs(my - CFG.keysY) < 45) drag = 1;
            }
            return super.mouseClicked(mx, my, b);
        }

        @Override
        public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
            if (drag == 0) { CFG.hudX = (int)mx; CFG.hudY = (int)my; }
            if (drag == 1) { CFG.keysX = (int)mx; CFG.keysY = (int)my; }
            return super.mouseDragged(mx, my, b, dx, dy);
        }

        @Override
        public boolean mouseReleased(double mx, double my, int b) { if (drag != -1) { drag = -1; save(); } return super.mouseReleased(mx, my, b); }

        @Override
        public void render(DrawContext ctx, int mx, int my, float d) {
            this.renderBackground(ctx, mx, my, d);
            ctx.drawCenteredTextWithShadow(this.textRenderer, "§d§lVELOCE CLIENT §7// ПЕРЕТАСКИВАЙ HUD МЫШКОЙ", this.width / 2, this.height / 2 - 100, 0xFFFFFF);
            super.render(ctx, mx, my, d);
        }
    }
}
