package com.example.yetihunt.client;

import com.example.yetihunt.entity.DroneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import com.example.yetihunt.registry.ModItems;

import java.util.Random;

/** Экран камеры дрона: старый телевизор с помехами, заряд сверху, число батарей. */
public class DroneOverlay implements IGuiOverlay {
    private static int argb(int a, int r, int g, int b) {
        return (Math.max(0, Math.min(255, a)) << 24) | (r << 16) | (g << 8) | b;
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int w, int h) {
        if (!ClientDroneState.active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null
                || !(mc.level.getEntity(ClientDroneState.droneId) instanceof DroneEntity drone)) return;

        float interf = ClientDroneState.interference;
        long t = System.currentTimeMillis();
        Random rnd = new Random(t / 40L);
        Font font = mc.font;

        // общий зеленовато-серый тон старого экрана
        g.fill(0, 0, w, h, argb(28, 10, 30, 20));

        // строчная развёртка
        for (int y = 0; y < h; y += 3) g.fill(0, y, w, y + 1, argb(46, 0, 0, 0));

        // виньетка по краям
        for (int i = 0; i < 14; i++) {
            float k = 1.0F - i / 14.0F;
            int a = (int) (150 * k * k);
            int s = i * 5;
            g.fill(s, 0, s + 5, h, argb(a, 0, 0, 0));
            g.fill(w - s - 5, 0, w - s, h, argb(a, 0, 0, 0));
            int sv = i * 4;
            g.fill(0, sv, w, sv + 4, argb(a, 0, 0, 0));
            g.fill(0, h - sv - 4, w, h - sv, argb(a, 0, 0, 0));
        }

        // медленно ползущая полоса
        int bandY = (int) ((t / 9L) % (h + 160)) - 80;
        g.fillGradient(0, bandY, w, bandY + 40, argb(0, 255, 255, 255), argb(26, 255, 255, 255));
        g.fillGradient(0, bandY + 40, w, bandY + 80, argb(26, 255, 255, 255), argb(0, 255, 255, 255));

        // редкие «поехали» помехи
        Random gr = new Random(t / 650L);
        if (gr.nextFloat() < 0.28F + interf * 0.6F) {
            int bars = 1 + gr.nextInt(3);
            for (int i = 0; i < bars; i++) {
                int y = gr.nextInt(h);
                int th = 2 + gr.nextInt(10);
                g.fill(0, y, w, y + th, argb(40, 255, 255, 255));
                g.fill(0, y + 1, w, y + 2, argb(70, 120, 255, 255));
                g.fill(0, y + th - 1, w, y + th, argb(70, 255, 100, 200));
            }
        }

        // «снег»
        int dots = 90 + (int) (interf * 1400.0F);
        for (int i = 0; i < dots; i++) {
            int x = rnd.nextInt(w);
            int y = rnd.nextInt(h);
            int gray = 110 + rnd.nextInt(145);
            int a = (int) ((18 + rnd.nextInt(60)) * (0.5F + interf * 1.6F));
            int sz = rnd.nextInt(5) == 0 ? 2 : 1;
            g.fill(x, y, x + sz, y + sz, argb(a, gray, gray, gray));
        }

        // сильные помехи, когда рядом йети
        if (interf > 0.03F) {
            g.fill(0, 0, w, h, argb((int) (interf * 105), 20, 20, 22));
            int bars = (int) (interf * 16);
            for (int i = 0; i < bars; i++) {
                int y = rnd.nextInt(h);
                int th = 6 + rnd.nextInt(26);
                int gray = 120 + rnd.nextInt(120);
                g.fill(0, y, w, y + th, argb((int) ((40 + rnd.nextInt(80)) * interf), gray, gray, gray));
            }
            if (interf > 0.6F) {
                int blocks = (int) ((interf - 0.6F) * 90);
                for (int i = 0; i < blocks; i++) {
                    int bw = 20 + rnd.nextInt(160);
                    int bh = 3 + rnd.nextInt(18);
                    int x = rnd.nextInt(w);
                    int y = rnd.nextInt(h);
                    int gray = 90 + rnd.nextInt(150);
                    g.fill(x, y, x + bw, y + bh, argb((int) (interf * 120), gray, gray, gray));
                }
            }
            if (interf > 0.85F && rnd.nextInt(6) == 0) g.fill(0, 0, w, h, argb(70, 230, 230, 230));
        }

        // --- интерфейс: заряд дрона и батареи
        int charge = drone.getSyncedCharge();
        float frac = Math.max(0.0F, Math.min(1.0F, charge / (float) DroneEntity.CHARGE_MAX));
        int sec = Math.max(0, charge) / 20;
        boolean blink = (t / 400L) % 2L == 0L;
        int fillColor = frac > 0.4F ? argb(255, 90, 230, 110) : frac > 0.15F ? argb(255, 240, 210, 70)
                : (blink ? argb(255, 240, 70, 60) : argb(255, 120, 30, 30));
        int text = argb(255, 200, 255, 205);

        int bx = 16, by = 14, bw = 96, bh = 12;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, argb(255, 200, 255, 205));
        g.fill(bx, by, bx + bw, by + bh, argb(255, 10, 20, 12));
        g.fill(bx, by, bx + (int) (bw * frac), by + bh, fillColor);
        g.fill(bx + bw + 1, by + 3, bx + bw + 4, by + bh - 3, argb(255, 200, 255, 205));
        g.drawString(font, Component.translatable("hud.yetihunt.battery"), bx, by + bh + 4, text, true);
        g.drawString(font, String.format("%d:%02d", sec / 60, sec % 60), bx + 28, by + bh + 4, text, true);

        int count = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (s.is(ModItems.BATTERY.get())) count += s.getCount();
        }
        Component batteries = Component.translatable("hud.yetihunt.batteries", count);
        g.drawString(font, batteries, w - 16 - font.width(batteries), by + 2, text, true);

        if (blink) {
            g.fill(w / 2 - 38, by + 2, w / 2 - 32, by + 8, argb(255, 240, 60, 50));
        }
        g.drawString(font, "REC", w / 2 - 28, by, text, true);

        if (frac <= 0.15F && blink) {
            g.drawCenteredString(font, Component.translatable("hud.yetihunt.low"), w / 2, by + 20,
                    argb(255, 255, 90, 80));
        }

        int dist = (int) drone.distanceTo(mc.player);
        g.drawString(font, Component.translatable("hud.yetihunt.dist", dist, (int) drone.getY()),
                16, h - 24, text, true);
        Component exit = Component.translatable("hud.yetihunt.exit");
        g.drawString(font, exit, w - 16 - font.width(exit), h - 24, argb(200, 170, 230, 180), true);
    }
}
