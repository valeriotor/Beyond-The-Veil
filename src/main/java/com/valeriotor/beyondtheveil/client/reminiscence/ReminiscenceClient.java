package com.valeriotor.beyondtheveil.client.reminiscence;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import com.valeriotor.beyondtheveil.client.ClientUtil;
import com.valeriotor.beyondtheveil.client.KeyBindings;
import com.valeriotor.beyondtheveil.client.event.RenderEvents;
import com.valeriotor.beyondtheveil.client.gui.elements.ShortcutHint;
import com.valeriotor.beyondtheveil.client.util.DataUtilClient;
import com.valeriotor.beyondtheveil.dreaming.dreams.Reminiscence;
import com.valeriotor.beyondtheveil.dreaming.dreams.ReminiscenceAnimal;
import com.valeriotor.beyondtheveil.dreaming.dreams.ReminiscenceUnderground;
import com.valeriotor.beyondtheveil.dreaming.dreams.ReminiscenceWaypoint;
import com.valeriotor.beyondtheveil.lib.PlayerDataLib;
import com.valeriotor.beyondtheveil.lib.References;
import com.valeriotor.beyondtheveil.networking.GenericToServerPacket;
import com.valeriotor.beyondtheveil.networking.Messages;
import com.valeriotor.beyondtheveil.util.DataUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public abstract class ReminiscenceClient {

    private static int reminisceTimePressed = 0;
    private static boolean preventScreenOpen = false;
    private static int selectedReminiscence = -1;
    private static final List<ReminiscenceClient> reminiscences = new ArrayList<>();
    private static ShortcutHint nextHint;

    protected abstract void render(RenderGuiOverlayEvent event);

    protected void tick() {
    }

    protected void reset() {
    }

    protected void stop() {
    }

    protected void nextReminiscence() {
        stop();
    }

    protected void mouseScroll(InputEvent.MouseScrollingEvent event) {
    }

    public static void renderReminiscence(RenderGuiOverlayEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            if (reminisceTimePressed > 0) {
                GuiGraphics guiGraphics = event.getGuiGraphics();
                PoseStack poseStack = guiGraphics.pose();
                poseStack.pushPose();
                poseStack.translate(0, 0, 10);
                Matrix4f matrix4f = poseStack.last().pose();
                Window window = Minecraft.getInstance().getWindow();
                int alpha = reminisceTimePressed >= 20 ? 255 : (int) (Math.pow((reminisceTimePressed - 1 + event.getPartialTick()) / 40, 2) * 255);

                RenderEvents.innerFill(matrix4f, 0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight(), alpha << 24);

                if (!reminiscences.isEmpty() && reminisceTimePressed >= 20) {
                    reminiscences.get(selectedReminiscence).render(event);
                    if (reminiscences.size() > 1 && !DataUtil.getBoolean(player, PlayerDataLib.changed_reminiscence.name())) {
                        if (nextHint == null) {
                            MutableComponent next = Component.translatable("gui.reminiscence.next");
                            int hintsTextWidth = Minecraft.getInstance().font.width(next) + 20;
                            nextHint = new ShortcutHint(20, next, KeyBindings.reminisce, hintsTextWidth, 70);
                        }
                        int height = window.getGuiScaledHeight();
                        guiGraphics.fill(0, height - 60, nextHint.getWidth() + 40, height - 5, 0x77000000);
                        poseStack.pushPose();
                        poseStack.translate(20, height - 55, 0);
                        nextHint.render(poseStack, guiGraphics, 0xFFFFFFFF, 0, 0, event.getPartialTick());
                        poseStack.popPose();

                    }
                }

                poseStack.popPose();
            }
        }

    }


    public static void tickEvent(TickEvent.ClientTickEvent event) {

        if (reminisceTimePressed < 20) {
            if (KeyBindings.reminisce.isDown() && Minecraft.getInstance().screen == null) {
                reminisceTimePressed++;
                preventScreenOpen = false;
                if (reminisceTimePressed == 20 && Minecraft.getInstance().player != null) {
                    Messages.sendToServer(new GenericToServerPacket(GenericToServerPacket.MessageType.REMINISCING_START));
                    DataUtil.setBoolean(Minecraft.getInstance().player, PlayerDataLib.reminiscing.name(), true, true);
                    if (!reminiscences.isEmpty()) {
                        reminiscences.get(selectedReminiscence).reset();
                    }
                }
            } else if (reminisceTimePressed > 0) {
                reminisceTimePressed--;
                if (reminisceTimePressed < 15) {
                    preventScreenOpen = false;
                }
            }
        } else if (reminiscences.size() > 0) {
            reminiscences.get(selectedReminiscence).tick();
            if (reminiscences.get(selectedReminiscence) instanceof SoundReminiscenceClient) {
                ClientUtil.stopMusic();
            }
        }
    }

    public static void keyInputEvent(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_PRESS && reminisceTimePressed >= 20) {
            if ((event.getKey() == GLFW.GLFW_KEY_ESCAPE || event.getKey() == Minecraft.getInstance().options.keyInventory.getKey().getValue())) {
                reminisceTimePressed = 19;
                if (selectedReminiscence != -1 && selectedReminiscence < reminiscences.size()) {
                    reminiscences.get(selectedReminiscence).stop();
                }
                Minecraft.getInstance().setScreen(null);
                preventScreenOpen = true;
                if (Minecraft.getInstance().player != null) {
                    Messages.sendToServer(new GenericToServerPacket(GenericToServerPacket.MessageType.REMINISCING_STOP));
                    DataUtil.setBoolean(Minecraft.getInstance().player, PlayerDataLib.reminiscing.name(), false, true);
                }
            } else if (event.getKey() == KeyBindings.reminisce.getKey().getValue()) {
                if (reminiscences.size() > 1) {
                    reminiscences.get(selectedReminiscence).reset();
                    reminiscences.get(selectedReminiscence).nextReminiscence();
                    selectedReminiscence++;
                    selectedReminiscence %= reminiscences.size();
                    LocalPlayer p = Minecraft.getInstance().player;
                    if (p != null && !DataUtil.getBoolean(p, PlayerDataLib.changed_reminiscence.name())) {
                        DataUtilClient.setBooleanAndSync(PlayerDataLib.changed_reminiscence.name(), true, false);
                    }
                }
            }
        }
    }

    public static void mouseScrollEvent(InputEvent.MouseScrollingEvent event) {
        if (reminiscences.size() > 0 && reminisceTimePressed >= 20) {
            reminiscences.get(selectedReminiscence).mouseScroll(event);
        }
    }

    public static void screenOpenEvent(ScreenEvent.Opening event) {
        if (preventScreenOpen && event.getScreen() != null) {
            event.setCanceled(true);
            preventScreenOpen = false;
        }
    }

    /**
     * Should be called everytime reminiscences change, i.e. every time NBT data is loaded or synced
     */
    public static void reloadReminiscences() {
        Map<String, Reminiscence> reminiscenceMap = DataUtil.getReminiscences(DataUtilClient.getPlayer());
        reminiscences.clear();
        for (Map.Entry<String, Reminiscence> e : reminiscenceMap.entrySet().stream().sorted(Comparator.comparing(Map.Entry::getKey)).toList()) {
            ReminiscenceClient r;
            if (e.getValue() instanceof ReminiscenceUnderground ru) {
                r = new ReminiscenceClientUnderground(ru);
            } else if (e.getValue() instanceof ReminiscenceWaypoint rw) {
                r = new ReminiscenceClientWaypoint(rw);
            } else if (e.getValue() instanceof ReminiscenceAnimal ra) {
                r = new ReminiscenceClientAnimal(ra);
            } else if (e.getValue() instanceof Reminiscence.EmptyReminiscence rw) {
                r = new TextReminiscenceClient(Component.translatable("reminiscence.EMPTY"));
            } else if (e.getValue() instanceof Reminiscence.TextReminiscence rw) {
                r = new TextReminiscenceClient(rw);
            } else if (e.getValue() instanceof Reminiscence.SoundReminiscence rw) {
                r = new SoundReminiscenceClient(rw);
            } else {
                throw new IllegalArgumentException("Unknown reminiscence " + e.getValue().toString());
            }
            reminiscences.add(r);
        }
        if (reminiscences.size() > 0) {
            selectedReminiscence = 0;
        } else {
            selectedReminiscence = -1;
        }

    }

    public static class TextReminiscenceClient extends ReminiscenceClient {

        private final Component translated;
        private int counter = 1;

        public TextReminiscenceClient(Component translated) {
            this.translated = translated;
        }

        public TextReminiscenceClient(Reminiscence.TextReminiscence rw) {
            this(rw.getText());
        }

        @Override
        protected void render(RenderGuiOverlayEvent event) {
            String translatable = translated.getString();
            String sub = translatable.substring(0, Math.min(counter, translatable.length()));
            int guiScaledWidth = event.getWindow().getGuiScaledWidth();
            int guiScaledHeight = event.getWindow().getGuiScaledHeight();
            GuiGraphics guiGraphics = event.getGuiGraphics();
            PoseStack pose = guiGraphics.pose();
            pose.pushPose();
            pose.translate(guiScaledWidth / 2, guiScaledHeight / 2, 0);
            float factor = guiScaledWidth / 300F;
            List<FormattedCharSequence> split = Minecraft.getInstance().font.split(Component.literal(sub), (int) (guiScaledWidth / factor));
            pose.scale(factor, factor, 1);
            for (int i = 0; i < split.size(); i++) {
                guiGraphics.drawCenteredString(Minecraft.getInstance().font, split.get(i), 0, 20 * i - 10 * (split.size() - 1), 0xFFFFFFFF);
            }
            pose.popPose();
        }

        @Override
        protected void tick() {
            counter++;
        }
    }

    public static class SoundReminiscenceClient extends ReminiscenceClient {

        private final String soundKey;
        private SoundInstance instance;
        private int counter = 0;

        public SoundReminiscenceClient(Reminiscence.SoundReminiscence rw) {
            soundKey = rw.getSoundKey();
        }

        @Override
        protected void render(RenderGuiOverlayEvent event) {
        }

        @Override
        protected void tick() {
            counter++;
            if (counter == 1) {
                SoundEvent value = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(References.MODID, soundKey));
                if (value != null) {
                    instance = SimpleSoundInstance.forUI(value, 1);
                    Minecraft.getInstance().getSoundManager().play(instance);
                }
            }
        }

        @Override
        protected void stop() {
            if (instance != null && Minecraft.getInstance().getSoundManager().isActive(instance)) {
                Minecraft.getInstance().getSoundManager().stop(instance);
            }
        }

        @Override
        protected void reset() {
            counter = 0;
        }
    }


}
