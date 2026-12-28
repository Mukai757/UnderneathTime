package cn.mukai.underneathtime.gear;

import cn.mukai.underneathtime.client.Ink;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static cn.mukai.underneathtime.gear.Implements.text;

/** A 286×224 sky chart. All slot and button positions agree with the server menu. */
final class DialScreen extends AbstractContainerScreen<DialMenu> {
    private static final int BACK = 0xFF090F27;
    private static final int PANEL = 0xFF121E40;
    private static final int EDGE = 0xFF536B9B;
    private static final int GOLD = 0xFFF4D39B;
    private static final int MUTE = 0xFFBDCCEA;
    private static final int WHITE = 0xFFEEF4FF;
    private static final int CYAN = 0xFF95E6FF;
    private static final int LIGHT = 0xFFD5C5FF;
    private static final int RED = 0xFFFFA69F;
    private static final int SX = 13;
    private static final int SY = 37;
    private static final int STRIDE = 33;
    private static final int HELP = 99;
    private static final int CLOSE = 100;

    private static final Button[] BUTTONS = {
            new Button(242, 9, 15, 15, HELP, "?"),
            new Button(261, 9, 15, 15, CLOSE, "×"),
            new Button(184, 126, 90, 21, DialMenu.POWER, ""),
            new Button(184, 151, 43, 21, DialMenu.MINUTE, "+1m"),
            new Button(231, 151, 43, 21, DialMenu.TEN, "+10m"),
            new Button(184, 176, 43, 25, DialMenu.HOUR, "+1h"),
            new Button(231, 176, 43, 25, DialMenu.EMPTY, "")
    };

    private record Button(int x, int y, int w, int h, int action, String label) {
        boolean contains(int mx, int my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private int selected = -1;
    private int lastReply;
    private long replyUntil;
    private boolean help;

    DialScreen(DialMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 286;
        imageHeight = 224;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        int mx = mouseX - leftPos, my = mouseY - topPos;
        if (help) {
            g.pose().pushPose();
            g.pose().translate(leftPos, topPos, 350);
            drawHelp(g);
            g.pose().popPose();
            return;
        }
        int slot = socketAt(mx, my);
        List<Rune> runes = Dial.sequence(menu.current());
        if (slot >= 0 && slot < runes.size()) {
            Rune rune = runes.get(slot);
            Circuit circuit = Circuit.evaluate(runes);
            List<Component> lines = new ArrayList<>();
            lines.add(Implements.moduleName(rune).copy().withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable("item." + Gear.ID + "." + rune.id + ".tip"));
            lines.add(text("load_here", circuit.outgoingHeat(slot)).withStyle(ChatFormatting.GOLD));
            if (circuit.has(rune)) {
                lines.add(text("strength", decimal(circuit.level(rune))).withStyle(ChatFormatting.GREEN));
            }
            if (circuit.note(slot) != Circuit.Note.OK) {
                lines.add(text("note." + circuit.note(slot).name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.RED));
            }
            lines.add(text("socket_controls").withStyle(ChatFormatting.GRAY));
            g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
            return;
        }
        for (Button button : BUTTONS) {
            if (button.contains(mx, my)) {
                String hint = switch (button.action) {
                    case HELP -> "help";
                    case CLOSE -> "close";
                    case DialMenu.POWER -> "power_info";
                    case DialMenu.EMPTY -> "return_info";
                    default -> "deposit_info";
                };
                g.renderTooltip(font, text(hint), mouseX, mouseY);
                return;
            }
        }
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override
    protected void renderBg(GuiGraphics g, float delta, int mouseX, int mouseY) {
        ItemStack gear = menu.current();
        if (menu.serial() != lastReply) {
            lastReply = menu.serial();
            replyUntil = Util.getMillis() + 2200;
        }
        int mx = mouseX - leftPos, my = mouseY - topPos;
        List<Rune> runes = Dial.sequence(gear);
        if (selected >= runes.size()) selected = -1;
        int capacity = Circuit.capacity(Dial.depth(gear), runes.contains(Rune.AMPLIFY));
        Circuit circuit = Circuit.evaluate(runes);
        int pieces = minecraft.player == null ? 0 : Dial.pieces(minecraft.player);
        int cost = circuit.cost(gear.isEnchanted(), pieces);
        int charge = Dial.charge(gear);
        boolean active = Dial.powered(gear);
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);

        Ink.panel(g, 0, 0, imageWidth, imageHeight);
        float t = Ink.now();
        int glow = active ? CYAN : GOLD;
        Ink.light(g, 22, 16, 16, glow, active ? .82f : .48f, false);
        g.renderItem(gear, 14, 8);
        fit(g, title.getString(), 35, 12, 50, GOLD);
        jewel(g, 90, 16, EDGE);
        fit(g, gear.getHoverName().getString(), 97, 12, 78, WHITE);
        Ink.seal(g, 177, 9, 14, 1);
        fit(g, Dial.duration(charge), 194, 12, 45, active ? CYAN : WHITE);
        int filled = charge == 0 ? 0 : Math.max(1, 262 * charge / Circuit.CAP);
        g.fill(12, 28, 274, 31, BACK);
        g.fill(12, 29, 274, 30, EDGE);
        if (filled > 0) {
            g.fill(12, 28, 12 + filled, 31, active ? 0xFF38649C : 0xFF724D53);
            g.fill(12, 29, 12 + filled, 30, glow);
            if (active) Ink.light(g, 12 + filled, 29, 7, glow, .82f, true);
        }
        for (int i = 0; i <= 12; ++i) {
            int x = 12 + i * 262 / 12;
            if (i % 6 == 0) jewel(g, x, 29, i * 262 / 12 <= filled ? glow : EDGE);
            else g.fill(x, 28, x + 1, 31, MUTE);
        }

        // Repeat the left-to-right order in the filaments between the eight faces.
        for (int i = 1; i < Circuit.MAX; i++) {
            int x = SX + STRIDE * i;
            int line = i < runes.size() ? (active ? CYAN : MUTE) : i < capacity ? EDGE : 0xFF334466;
            g.fill(x - 6, SY + 14, x, SY + 15, line);
            g.fill(x - 4, SY + 13, x - 3, SY + 16, line);
            g.fill(x - 3, SY + 14, x - 2, SY + 15, WHITE);
        }
        if (active && runes.size() > 1) {
            int px = SX + 14 + (int) ((t / 3f % 1f) * STRIDE * (runes.size() - 1));
            Ink.light(g, px, SY + 14, 15, CYAN, .85f, true);
        }

        for (int i = 0; i < Circuit.MAX; i++) {
            int x = SX + STRIDE * i;
            boolean hit = i == socketAt(mx, my);
            boolean occupied = i < runes.size();
            boolean open = i < capacity;
            boolean warning = occupied && circuit.note(i) != Circuit.Note.OK;
            int edge = i == selected ? GOLD : hit && open ? WHITE : warning ? RED
                    : occupied ? CYAN : open ? 0xFF859EC9 : 0xFF394D72;
            int top = i == selected ? 0xFF72525A : warning ? 0xFF6C304D : occupied ? 0xFF295080
                    : open ? 0xFF24386A : 0xFF152039;
            bevel(g, x, SY, 28, 28, edge, top, occupied ? PANEL : BACK);
            if (occupied || open) {
                g.fill(x + 8, SY + 2, x + 20, SY + 3, 0x5382B1F7);
                g.fill(x + 8, SY + 25, x + 20, SY + 26, 0x77536B9B);
            }
            if (i == selected || hit && open) {
                jewel(g, x + 14, SY, edge);
                jewel(g, x + 14, SY + 27, edge);
            }
            if (occupied) {
                float wave = (float) (.5 + .5 * Math.cos(t * Math.PI * 2 / 3 - i * .9));
                if (active || i == selected) Ink.light(g, x + 14, SY + 14, 15, edge, .46f + .39f * wave, false);
                g.renderItem(new ItemStack(Gear.GLYPHS.get(runes.get(i)).get()), x + 6, SY + 6);
                if (warning) {
                    g.fill(x + 21, SY + 1, x + 27, SY + 11, 0xFF461F3B);
                    centred(g, "!", x + 24, SY + 2, RED);
                }
            } else if (open) {
                int ray = hit ? WHITE : MUTE;
                g.fill(x + 13, SY + 9, x + 15, SY + 19, ray);
                g.fill(x + 9, SY + 13, x + 19, SY + 15, ray);
                for (int k = 0; k < 4; k++) {
                    int ax = x + 9 + k % 2 * 9, ay = SY + 9 + k / 2 * 9;
                    g.fill(ax, ay, ax + 1, ay + 1, EDGE);
                }
            } else {
                frame(g, x + 11, SY + 8, 6, 7, EDGE, BACK);
                g.fill(x + 9, SY + 12, x + 19, SY + 19, EDGE);
                g.fill(x + 9, SY + 12, x + 19, SY + 13, 0xFF8295BF);
                g.fill(x + 13, SY + 14, x + 15, SY + 17, BACK);
            }
            centred(g, "0" + (i + 1), x + 14, 68, occupied || open ? edge : EDGE);
        }

        bevel(g, 10, 80, 266, 28, EDGE, 0xFF223864, BACK);
        Ink.seal(g, 14, 82, 12, 22);
        fit(g, text("heat_line", circuit.extraCost(), cost).getString(), 29, 84, 105, GOLD);
        Ink.seal(g, 145, 82, 12, 9);
        fit(g, text("suit_line", pieces, capacity).getString(), 160, 84, 110, LIGHT);
        String readout = text("budget", Dial.duration(charge / cost), circuit.steps()).getString();
        int colour = MUTE;

        int hovered = inventoryAt(mx, my);
        if (hovered >= 0) {
            Rune rune = Dial.module(menu.getSlot(hovered).getItem());
            if (rune != null) {
                var next = new ArrayList<>(runes);
                next.add(rune);
                if (!rune.accepts(Dial.mount(gear))) {
                    readout = text("reply.incompatible").getString();
                    colour = RED;
                } else if (runes.contains(rune)) {
                    readout = text("reply.duplicate").getString();
                    colour = RED;
                } else if (next.size() > Circuit.capacity(Dial.depth(gear), next.contains(Rune.AMPLIFY))) {
                    readout = text("reply.full").getString();
                    colour = RED;
                } else {
                    Circuit preview = Circuit.evaluate(next);
                    Circuit.Note note = preview.note(next.size() - 1);
                    readout = note == Circuit.Note.OK
                            ? text("forecast", preview.extraCost(), preview.cost(gear.isEnchanted(), pieces)).getString()
                            : text("note." + note.name().toLowerCase(Locale.ROOT)).getString();
                    colour = note == Circuit.Note.OK ? CYAN : RED;
                }
            }
        }
        jewel(g, 20, 100, colour);
        fit(g, readout, 29, 96, 241, colour);
        Ink.seal(g, 12, 111, 13, 6);
        fit(g, text("inventory").getString(), 29, 113, 143, WHITE);
        Ink.seal(g, 184, 111, 13, 18);
        fit(g, text("reserve").getString(), 199, 113, 75, WHITE);
        g.fill(178, 115, 179, 199, 0xFF364A70);
        jewel(g, 178, 115, EDGE);
        jewel(g, 178, 199, EDGE);
        g.fill(12, 182, 173, 183, 0xFF384465);
        strokes(g, () -> {
            for (var slot : menu.slots) {
                boolean held = slot.index == menu.heldIndex;
                boolean usable = slot.getItem().getItem() instanceof Implements.Glyph
                        || slot.getItem().getItem() instanceof Implements.Part;
                int rim = held ? GOLD : usable ? 0xFF74CBE8 : slot.index < 9 ? 0xFF465681 : 0xFF2C3C61;
                frame(g, slot.x - 1, slot.y - 1, 18, 18, rim,
                        held ? 0xFF52364C : usable ? 0xFF163A65 : 0xFF101936);
                g.fill(slot.x, slot.y, slot.x + 16, slot.y + 1, held || usable ? 0x55FFFFFF : 0xFF080F26);
                if (held || usable) {
                    g.fill(slot.x, slot.y, slot.x + 2, slot.y + 2, WHITE);
                    g.fill(slot.x + 14, slot.y + 14, slot.x + 16, slot.y + 16, rim);
                }
            }
        });
        for (Button button : BUTTONS) {
            boolean hover = button.contains(mx, my);
            String label = switch (button.action) {
                case DialMenu.POWER -> text(active ? "stop" : "start").getString();
                case DialMenu.EMPTY -> text("withdraw").getString();
                default -> button.label;
            };
            boolean power = button.action == DialMenu.POWER;
            int fg = hover ? GOLD : power ? (active ? GOLD : CYAN) : button.action == DialMenu.EMPTY ? LIGHT : WHITE;
            int rim = hover || power ? fg : EDGE;
            int top = hover ? 0xFF6B5156 : power ? active ? 0xFF63475A : 0xFF285D8B : 0xFF314876;
            bevel(g, button.x, button.y, button.w, button.h, rim, top, hover ? 0xFF352A45 : PANEL);
            if (power) {
                jewel(g, button.x + 2, button.y + 10, rim);
                jewel(g, button.x + button.w - 3, button.y + 10, rim);
            }
            int cx = button.x + button.w / 2;
            if (power && font.width(label) <= 58) {
                Ink.seal(g, cx - font.width(label) / 2 - 9, button.y + 4, 13, active ? 7 : 12);
                cx += 8;
            }
            centred(g, label, cx, button.y + (button.h - 8) / 2, fg);
        }
        g.fill(15, 205, 271, 206, 0xFF34476D);
        if (Util.getMillis() < replyUntil) {
            fit(g, text(menu.feedback().key()).getString(), 16, 208, 253, menu.feedback().ok() ? CYAN : RED);
        } else {
            fit(g, text(selected < 0 ? "footer" : "swap_hint").getString(), 16, 208, 253, selected < 0 ? MUTE : GOLD);
        }
        g.pose().popPose();
    }

    private void drawHelp(GuiGraphics g) {
        g.fill(1, 1, 285, 223, BACK);
        Ink.vellum(g, 3, 3, 280, 218);
        g.fill(8, 8, 278, 26, 0xFF1B2953);
        Ink.seal(g, 13, 9, 16, 0);
        fit(g, text("help").getString(), 33, 13, 236, GOLD);
        int y = 33;
        for (int i = 1; i <= 12; i++) {
            if (i % 3 == 1) {
                int icon = switch (i) { case 1 -> 6; case 4 -> 15; case 7 -> 1; default -> 10; };
                bevel(g, 12, y + 4, 21, 23, 0xFF967A5F, 0xFF344975, BACK);
                Ink.seal(g, 14, y + 7, 17, icon);
            }
            fit(g, text("guide" + i).getString(), 38, y, 232, i % 3 == 1 ? 0xFF703B2E : 0xFF202E4F);
            y += 13;
            if (i % 3 == 0) {
                g.fill(16, y - 2, 270, y - 1, 0x74835F46);
                y += 3;
            }
        }
        centred(g, text("dismiss").getString(), 143, 204, 0xFF68432E);
    }

    private static void jewel(GuiGraphics g, int x, int y, int colour) {
        g.fill(x - 2, y, x + 3, y + 1, colour);
        g.fill(x, y - 2, x + 1, y + 3, colour);
        g.fill(x, y, x + 1, y + 1, WHITE);
    }

    private static void bevel(GuiGraphics g, int x, int y, int w, int h, int edge, int top, int bottom) {
        strokes(g, () -> drawBevel(g, x, y, w, h, edge, top, bottom));
    }

    // Batch only solid primitives in a native 1.20.1 GUI pass. Texture blits, text and items stay outside.
    @SuppressWarnings("deprecation")
    private static void strokes(GuiGraphics g, Runnable commands) {
        g.drawManaged(commands);
    }

    private static void drawBevel(GuiGraphics g, int x, int y, int w, int h, int edge, int top, int bottom) {
        g.fillGradient(x + 1, y + 2, x + w - 1, y + h - 2, top, bottom);
        g.fill(x + 3, y + 1, x + w - 3, y + 2, top);
        g.fill(x + 3, y + h - 2, x + w - 3, y + h - 1, bottom);
        g.fill(x + 3, y, x + w - 3, y + 1, edge);
        g.fill(x + 3, y + h - 1, x + w - 3, y + h, edge);
        g.fill(x, y + 3, x + 1, y + h - 3, edge);
        g.fill(x + w - 1, y + 3, x + w, y + h - 3, edge);
        for (int i = 0; i < 4; i++) {
            int a = x + 1 + i % 2 * (w - 3), b = y + 1 + i / 2 * (h - 3);
            int end = a - i % 2;
            g.fill(end, b, end + 2, b + 1, edge);
            g.fill(a, b + (i < 2 ? 1 : -1), a + 1, b + (i < 2 ? 2 : 0), edge);
        }
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h, int edge, int body) {
        g.fill(x, y, x + w, y + h, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, body);
    }

    private void centred(GuiGraphics g, String label, int x, int y, int colour) {
        g.drawString(font, label, x - font.width(label) / 2, y, colour, false);
    }

    private void fit(GuiGraphics g, String s, int x, int y, int width, int colour) {
        int length = font.width(s);
        if (length <= width) {
            g.drawString(font, s, x, y, colour, false);
            return;
        }
        float scale = Math.max(.75f, (float) width / length);
        g.pose().pushPose();
        g.pose().translate(x, y + 1, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, font.plainSubstrByWidth(s, (int) (width / scale)), 0, 0, colour, false);
        g.pose().popPose();
    }

    private static String decimal(double value) { return String.format(Locale.ROOT, "%.2f", value); }

    private int inventoryAt(int mx, int my) {
        for (var slot : menu.slots) {
            if (mx >= slot.x - 1 && mx <= slot.x + 16 && my >= slot.y - 1 && my <= slot.y + 16) return slot.index;
        }
        return -1;
    }

    private static int socketAt(int mx, int my) {
        if (mx < SX || my < SY || my >= SY + 28) return -1;
        int slot = (mx - SX) / STRIDE;
        return slot < 8 && (mx - SX) % STRIDE < 28 ? slot : -1;
    }

    private void send(int action) {
        if (minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (help) { help = false; return true; }
        int mx = (int) x - leftPos, my = (int) y - topPos;
        int socket = socketAt(mx, my);
        if (socket >= 0 && socket < Dial.entries(menu.current()).size()) {
            if (button == 1) {
                send(DialMenu.TAKE + socket);
                selected = -1;
            } else if (button == 0) {
                if (selected == -1) selected = socket;
                else {
                    if (selected != socket) send(DialMenu.SWAP + 8 * Math.min(selected, socket) + Math.max(selected, socket));
                    selected = -1;
                }
            }
            return true;
        }
        selected = -1;
        if (button != 0) return true;
        for (Button control : BUTTONS) {
            if (control.contains(mx, my)) {
                if (control.action == HELP) help = true;
                else if (control.action == CLOSE) onClose();
                else send(control.action);
                return true;
            }
        }
        int index = inventoryAt(mx, my);
        if (index >= 0 && index != menu.heldIndex && menu.getSlot(index).hasItem()) send(index);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) { return true; }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (help) { help = false; return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
