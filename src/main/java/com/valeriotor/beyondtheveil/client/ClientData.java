package com.valeriotor.beyondtheveil.client;

import com.valeriotor.beyondtheveil.Registration;
import com.valeriotor.beyondtheveil.animation.AnimationRegistry;
import com.valeriotor.beyondtheveil.block.DreamFocusBlock;
import com.valeriotor.beyondtheveil.capability.PlayerDataProvider;
import com.valeriotor.beyondtheveil.capability.crossync.CrossSync;
import com.valeriotor.beyondtheveil.animation.Animation;
import com.valeriotor.beyondtheveil.capability.crossync.PlayerTransformation;
import com.valeriotor.beyondtheveil.client.animation.AnimationClient;
import com.valeriotor.beyondtheveil.animation.AnimationTemplate;
import com.valeriotor.beyondtheveil.client.gui.pool.BloodPoolGui;
import com.valeriotor.beyondtheveil.client.model.entity.AnimatedModel;
import com.valeriotor.beyondtheveil.client.sounds.CurrentSoundInstance;
import com.valeriotor.beyondtheveil.client.util.CrossSyncHolder;
import com.valeriotor.beyondtheveil.lib.BTVParticles;
import com.valeriotor.beyondtheveil.lib.BTVSounds;
import com.valeriotor.beyondtheveil.lib.PlayerDataLib;
import com.valeriotor.beyondtheveil.lib.References;
import com.valeriotor.beyondtheveil.rituals.bindings.BindingData;
import com.valeriotor.beyondtheveil.util.DataUtil;
import com.valeriotor.beyondtheveil.util.WaypointType;
import com.valeriotor.beyondtheveil.world.dimension.ArcheCycleData;
import com.valeriotor.beyondtheveil.world.dimension.BTVDimensions;
import com.valeriotor.beyondtheveil.world.saved.blood_pool.BloodPoolData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

@Mod.EventBusSubscriber(modid = References.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientData {

    private static ClientData instance = new ClientData();
    private boolean thirdPersonAnimOn;
    private int dreamFocusTime;
    private Map<Integer, Tuple<Integer, Float>> knockedOutVillagerIds = new HashMap<>();

    public static ClientData getInstance() {
        return instance;
    }

    public static void newInstance() {
        ClientData old = instance;
        instance = new ClientData();
        // any data that should survive after recreating player
        instance.bloodPoolData = old.bloodPoolData;
        instance.archeCycleData = old.archeCycleData;
    }

    //@SubscribeEvent
    //public static void logoutEvent(ClientPlayerNetworkEvent.LoggedOutEvent event) {
    //    instance = new ClientData();
    //}

    public final List<Waypoint> waypoints = new ArrayList<>();
    public ArcheCycleData archeCycleData = new ArcheCycleData();
    public CurrentSoundInstance newestCurrentSoundInstance = null;
    private BloodPoolData bloodPoolData = new BloodPoolData();
    private int contactTimer = 0;
    private int contactFogLevel = 0;
    private List<BlockPos> closeDeaths = new ArrayList<>();
    private int closestDeathTimer;
    private int blindnessTimer;
    private final Map<UUID, List<Animation>> playerAnimations = new HashMap<>();
    private final List<Animation> firstPersonAnimations = new ArrayList<>();

    public void addWaypoint(CompoundTag tag) {
        WaypointType type = WaypointType.valueOf(tag.getString("type"));
        for (Waypoint waypoint : waypoints) {
            if (waypoint.type == type) {
                return;
            }
        }
        waypoints.add(new Waypoint(type, BlockPos.of(tag.getLong("pos")), type.unlocalizedName));
    }

    public void addWaypoint(WaypointType type, BlockPos pos, String unlocalizedName) {
        waypoints.add(new Waypoint(type, pos, unlocalizedName));
    }

    public void removeWaypoint(CompoundTag tag) {
        WaypointType type = WaypointType.valueOf(tag.getString("type"));
        Iterator<Waypoint> waypointIterator = waypoints.listIterator();
        while (waypointIterator.hasNext()) {
            Waypoint wp = waypointIterator.next();
            if (wp.type == type) {
                waypointIterator.remove();
                break;
            }
        }
    }

    public HitResult getClientHitResult() {
        return Minecraft.getInstance().hitResult;
    }

    public void syncArcheData(CompoundTag tag) {
        archeCycleData = new ArcheCycleData(tag.getCompound("data"));
    }

    public void tickArcheCycleData() {
        if (archeCycleData != null) {
            archeCycleData.tick(false, null);
            long ticksInCycle = archeCycleData.ticksInCycle();
            /*if (ticksInCycle % 200 <= 0) {
                int soundIndex = (int) archeCycleTicksToSoundIndex(ticksInCycle);
                if(soundIndex < BTVSounds.CURRENTS_LIST.size()) {
                    if (newestCurrentSoundInstance != null) {
                        Minecraft.getInstance().getSoundManager().stop(newestCurrentSoundInstance);
                        newestCurrentSoundInstance = null;
                    }
                    if (ticksInCycle % 200 == 0) {
                        boolean slowStart = newestCurrentSoundInstance == null && soundIndex > 0 || true;
                        newestCurrentSoundInstance = new CurrentSoundInstance(BTVSounds.CURRENTS_LIST.get(soundIndex).get(), slowStart, soundIndex);
                        Minecraft.getInstance().getSoundManager().play(newestCurrentSoundInstance);

                    }
                    //CurrentSoundInstance old = newestCurrentSoundInstance;
                    //if (old != null) {
                        //Minecraft.getInstance().getSoundManager().stop(old);
                    //}
                }
            }*/
            if (ticksInCycle % 200 == 0) {
                int soundIndex = (int) archeCycleTicksToSoundIndex(ticksInCycle);
                if (soundIndex < BTVSounds.CURRENTS_LIST.size()) {
                    boolean slowStart = newestCurrentSoundInstance == null && soundIndex > 0;
                    //CurrentSoundInstance old = newestCurrentSoundInstance;
                    newestCurrentSoundInstance = new CurrentSoundInstance(BTVSounds.CURRENTS_LIST.get(soundIndex).get(), slowStart, soundIndex);
                    Minecraft.getInstance().getSoundManager().play(newestCurrentSoundInstance);
                }
            }
        }
    }

    private long archeCycleTicksToSoundIndex(long ticks) {
        return ticks / 20 / 10;
    }

    public void tick(TickEvent.ClientTickEvent event) {
        if (!Minecraft.getInstance().isPaused()) {
            if (contactTimer > 0) {
                if (contactFogLevel < 200) {
                    contactFogLevel++;
                }
                contactTimer--;
            } else if (contactFogLevel > 0) {
                contactFogLevel--;
            }
            LocalPlayer p = Minecraft.getInstance().player;
            if (closestDeathTimer > 0) {
                closestDeathTimer--;
            } else {
                ClientLevel l = Minecraft.getInstance().level;
                if (l != null && p != null && (p.getItemInHand(InteractionHand.MAIN_HAND).getItem() == Registration.SIGIL_PLAYER.get() || p.getItemInHand(InteractionHand.OFF_HAND).getItem() == Registration.SIGIL_PLAYER.get())) {
                    for (BlockPos closeDeath : closeDeaths) {
                        RandomSource r = p.getRandom();
                        for (int i = 0; i < 20; i++) {
                            l.addParticle(BTVParticles.BLOODSPILL.get(), closeDeath.getX() + r.nextDouble(), closeDeath.getY() + i / 10D, closeDeath.getZ() + r.nextDouble(), r.nextDouble() - 0.5, r.nextDouble() - 0.5, r.nextDouble() - 0.5);
                        }
                    }
                }
            }
            if (blindnessTimer > 0) {
                blindnessTimer--;
            }
            if (event.phase == TickEvent.Phase.END) {
                for (Iterator<Map.Entry<UUID, List<Animation>>> iterator = playerAnimations.entrySet().iterator(); iterator.hasNext(); ) {
                    Map.Entry<UUID, List<Animation>> e = iterator.next();
                    for (Iterator<Animation> iterator2 = e.getValue().iterator(); iterator2.hasNext(); ) {
                        Animation animation = iterator2.next();
                        animation.update();
                        if (animation.isDone()) {
                            iterator2.remove();
                        }
                    }
                    if (e.getValue().isEmpty()) {
                        iterator.remove();
                    }
                }
                for (Iterator<Animation> iterator = firstPersonAnimations.iterator(); iterator.hasNext(); ) {
                    Animation firstPersonAnimation = iterator.next();
                    firstPersonAnimation.update();
                    if (firstPersonAnimation.isDone()) {
                        iterator.remove();
                    }
                }
                // TEST LocalPlayer p = Minecraft.getInstance().player;
                // TEST if (p != null && (!playerAnimations.containsKey(p.getUUID()) || playerAnimations.get(p.getUUID()).isEmpty())) {
                // TEST     playerAnimations.computeIfAbsent(p.getUUID(), uuid -> new ArrayList<>()).add(new Animation(AnimationRegistry.player_default_test));
                // TEST }
            }
            if (p != null && p.level().dimension() == BTVDimensions.ARCHE_LEVEL && event.phase == TickEvent.Phase.END) {
                tickArcheCycleData();
            }
            if (p != null && event.phase == TickEvent.Phase.END) {
                CrossSync crossSync = CrossSyncHolder.getCrossSync(p);
                if (crossSync != null) {
                    if (crossSync.isDreamFocus()) {
                        if (dreamFocusTime <= 0) {
                            dreamFocusTime = DreamFocusBlock.DREAM_FOCUS_TIME;
                        } else {
                            dreamFocusTime--;
                        }
                        Vec3 lookAngle = p.getLookAngle().scale(0.1);
                        p.setDeltaMovement(lookAngle.x, lookAngle.y, lookAngle.z);
                    } else if (dreamFocusTime > 0) {
                        dreamFocusTime = 0;
                    }
                    if (p.tickCount % 10 == 0 && crossSync.getTransformation() == PlayerTransformation.DEEP_ONE && !DataUtil.getBoolean(p, PlayerDataLib.has_detransformed.name())) {
                        Minecraft.getInstance().gui.setOverlayMessage(Component.translatable("overlay.detransform", KeyBindings.transform.getTranslatedKeyMessage().getString()), false);
                    } else if (p.tickCount % 10 == 0 && crossSync.getTransformation() != null && crossSync.getTransformation().isCanExplode() && !DataUtil.getBoolean(p, PlayerDataLib.has_exploded.name())) {
                        Minecraft.getInstance().gui.setOverlayMessage(Component.translatable("overlay.explode", KeyBindings.transform.getTranslatedKeyMessage().getString()), false);
                    }
                }
            }
            knockedOutVillagerIds.replaceAll((id, counter) -> new Tuple<>(counter.getA() - 1, counter.getB()));
            knockedOutVillagerIds.entrySet().removeIf(e -> e.getValue().getA() <= 0);

            if (contactFogLevel > 0) {
                ClientUtil.stopMusic();
            }
        }
    }

    public boolean isVillagerKnockedOut(int id) {
        return knockedOutVillagerIds.containsKey(id);
    }

    public static float knockedOutVillagerYRot(int id) {
        return getInstance().knockedOutVillagerIds.getOrDefault(id, new Tuple<>(0, 0F)).getB();
    }

    public int getDreamFocusTime() {
        return dreamFocusTime;
    }

    public void knockoutVillager(int id, float yRot) {
        knockedOutVillagerIds.put(id, new Tuple<>(20, yRot));
    }

    public void toggleThirdPersonAnimations(boolean on) {
        thirdPersonAnimOn = on;
    }

    public List<Animation> getFirstPersonAnimations() {
        return firstPersonAnimations;
    }

    public Animation getFirstPersonAnimations(AnimatedModel<?> model) {
        for (Animation firstPersonAnimation : firstPersonAnimations) {
            if (firstPersonAnimation instanceof AnimationClient animClient && animClient.matchesModel(model)) {
                return firstPersonAnimation;
            }
        }
        return null;
    }

    public Animation getPlayerAnimation(UUID uuid, AnimatedModel<?> model) {
        if (!thirdPersonAnimOn) {
            return null;
        }
        for (Animation animation : playerAnimations.getOrDefault(uuid, new ArrayList<>())) {
            if (animation instanceof AnimationClient animClient && animClient.matchesModel(model)) {
                return animation;
            }
        }
        return null;
    }

    public void startPlayerAnimation(UUID playerId, int animationId) {
        AnimationTemplate template = AnimationRegistry.animationFromId(animationId);
        playerAnimations.computeIfAbsent(playerId, uuid -> new ArrayList<>()).add(AnimationClient.newAnimation(template));
        LocalPlayer p = Minecraft.getInstance().player;
        String name = template.getName();
        if (name.endsWith("_tp") && p != null && p.getUUID().equals(playerId)) {
            AnimationTemplate firstPersonVersion = AnimationRegistry.animationFromName(name.substring(0, name.length() - 2) + "fp");
            if (firstPersonVersion != null) {
                firstPersonAnimations.add(AnimationClient.newAnimation(firstPersonVersion));
            }
        }
    }

    public void renewContact() {
        contactTimer = 50;
    }

    public int getContactFogLevel() {
        return contactFogLevel;
    }

    public void syncPoolData(CompoundTag tag) {
        bloodPoolData = BloodPoolData.load(tag);
    }

    public BloodPoolData getBloodPoolData() {
        return bloodPoolData;
    }

    public void modifyPoolData(CompoundTag tag) {
        bloodPoolData.modifyPool(Minecraft.getInstance().level, tag);
        if (Minecraft.getInstance().screen instanceof BloodPoolGui gui) {
            gui.updateEntities();
        }
    }

    public void setClosestDeath(List<BlockPos> closeDeaths) {
        this.closeDeaths.clear();
        this.closeDeaths.addAll(closeDeaths);
        closestDeathTimer = 30;
    }

    public void blindCompletely() {
        blindnessTimer = 80;
    }

    public boolean isBlinded() {
        return blindnessTimer > 0;
    }

    public void syncBindingData(CompoundTag tag) {
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.getCapability(PlayerDataProvider.PLAYER_DATA).ifPresent(c -> {
                if (tag.contains("data")) {
                    c.setBindingData(new BindingData(tag.getCompound("data")));
                } else {
                    c.setBindingData(null);
                }
            });
        }
    }

    public static class Waypoint {
        private WaypointType type;
        public final BlockPos pos;
        public final String localizedName;

        public Waypoint(WaypointType type, BlockPos pos, String unlocalizedName) {
            this.type = type;
            this.pos = pos;
            this.localizedName = I18n.get(unlocalizedName);
        }
    }
}

