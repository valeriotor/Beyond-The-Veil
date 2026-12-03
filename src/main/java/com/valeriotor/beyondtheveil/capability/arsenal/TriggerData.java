package com.valeriotor.beyondtheveil.capability.arsenal;

import com.valeriotor.beyondtheveil.entity.WeeperEntity;
import com.valeriotor.beyondtheveil.surgery.arsenal.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;

import java.util.*;

public class TriggerData {
    private TargetingType triggerType;
    private TargetingType targetType;
    private List<UUID> restrictedTriggerers = new ArrayList<>();
    private List<UUID> restrictedTargets = new ArrayList<>();
    private List<UUID> ignoredPlayers = new ArrayList<>();
    private List<ArsenalEffect> effects = new ArrayList<>();
    private Burst burst;
    private UUID master = null;
    private int seeingDistance = 32;
    private boolean triggered = false;
    private int priority;
    private DyeColor mutex = null;

    public List<LivingEntity> getPotentialTargets(LivingEntity triggerableEntity) {
        TargetingType type = targetType == null ? (triggerableEntity instanceof WeeperEntity ? null : TargetingType.HOSTILE_NEARBY) : targetType;
        if (type == null) {
            return List.of();
        }
        if (type.isRestricted()) {
            return restrictedTargets.stream().map(uuid -> fromUUID((ServerLevel) triggerableEntity.level(), uuid)).toList();
        }
        return type.getPotentialTargets(triggerableEntity, this);
    }

    public List<LivingEntity> getTriggerers(LivingEntity triggerableEntity) {
        TargetingType type = triggerType == null ? (targetType == null ? (triggerableEntity instanceof WeeperEntity ? null : TargetingType.HOSTILE_NEARBY) : targetType) : triggerType;
        if (type == null) {
            return List.of();
        }
        if (type.isRestricted()) {
            return restrictedTriggerers.stream().map(uuid -> fromUUID((ServerLevel) triggerableEntity.level(), uuid)).toList();
        }
        return type.getPotentialTargets(triggerableEntity, this);
    }


    public void clearRestrictedTargets() {
        restrictedTargets.clear();
    }
    public void clearRestrictedTriggerers() {
        restrictedTriggerers.clear();
    }

    public void cleanLists(LivingEntity triggerableEntity) {
        if (triggerableEntity.level() instanceof ServerLevel level) {
            Iterator<UUID> iterator = restrictedTargets.listIterator();
            while (iterator.hasNext()) {
                LivingEntity target = fromUUID(level, iterator.next());
                if (target == null || target.isDeadOrDying() || target.distanceToSqr(triggerableEntity) > seeingDistance * seeingDistance) {
                    iterator.remove();
                }
            }
            iterator = restrictedTriggerers.listIterator();
            while (iterator.hasNext()) {
                LivingEntity target = fromUUID(level, iterator.next());
                if (target == null || target.isDeadOrDying() || target.distanceToSqr(triggerableEntity) > seeingDistance * seeingDistance) {
                    iterator.remove();
                }
            }
        }
    }

    private LivingEntity fromUUID(ServerLevel level, UUID uuid) {
        Entity entity = level.getEntity(uuid);
        return entity instanceof LivingEntity ? (LivingEntity) entity : null;
    }

    public void addRestrictedTriggerer(LivingEntity triggerer) {
        UUID uuid = triggerer.getUUID();
        if (!restrictedTriggerers.contains(uuid)) {
            restrictedTriggerers.add(uuid);
        }
    }

    public void addRestrictedTarget(LivingEntity target) {
        UUID uuid = target.getUUID();
        if (!restrictedTargets.contains(uuid)) {
            restrictedTargets.add(uuid);
        }
    }

    public TargetingType getTriggerType() {
        return triggerType;
    }

    public TargetingType getTargetType() {
        return targetType;
    }

    public void setTriggerType(TargetingType triggerType) {
        this.triggerType = triggerType;
    }

    public void setTargetType(TargetingType targetType) {
        this.targetType = targetType;
    }

    public UUID getMaster() {
        return master;
    }

    public void setMaster(UUID master) {
        this.master = master;
    }

    public List<UUID> getIgnoredPlayers() {
        return ignoredPlayers;
    }

    public void setTriggered(boolean triggered) {
        this.triggered = triggered;
    }

    public boolean isTriggered() {
        return triggered;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public int getPriority() {
        return priority;
    }

    public DyeColor getMutex() {
        return mutex;
    }

    public void setMutex(DyeColor mutex) {
        this.mutex = mutex;
    }

    public void setBurst(Burst burst) {
        this.burst = burst;
    }

    public void addEffect(ArsenalEffect effect) {
        this.effects.add(effect);
    }

    public Burst getBurst() {
        return burst;
    }

    public List<ArsenalEffect> getEffects() {
        return effects;
    }

    public CompoundTag saveToNBT(CompoundTag tag) {

        CompoundTag triggerersTag = new CompoundTag();
        CompoundTag targetsTag = new CompoundTag();
        CompoundTag ignoredPlayersTag = new CompoundTag();
        for (UUID uuid : restrictedTriggerers) {
            triggerersTag.putBoolean(uuid.toString(), true);
        }
        for (UUID uuid : restrictedTargets) {
            targetsTag.putBoolean(uuid.toString(), true);
        }
        for (UUID uuid : ignoredPlayers) {
            ignoredPlayersTag.putBoolean(uuid.toString(), true);
        }
        tag.put("triggerers", triggerersTag);
        tag.put("targets", targetsTag);
        tag.put("ignoredPlayers", ignoredPlayersTag);

        if (master != null) {
            tag.putUUID("master", master);
        }
        tag.putInt("seeingDistance", seeingDistance);

        if (triggerType != null) {
            tag.putString("triggerType", triggerType.name());
        }
        if (targetType != null) {
            tag.putString("targetType", targetType.name());
        }

        if (mutex != null) {
            tag.putInt("mutex", mutex.getId());
        }

        tag.putBoolean("triggered", triggered);
        tag.putInt("priority", priority);

        ListTag effectsListTag = new ListTag();
        tag.put("effects", effectsListTag);
        for (ArsenalEffect effect : effects) {
            effectsListTag.add(effect.writeToNBT(new CompoundTag()));
        }

        if (burst != null) {
            tag.put("burst", burst.writeToNBT(new CompoundTag()));
        }
        return tag;

    }

    private static final boolean DEBUG = false;

    public void loadFromNBT(CompoundTag tag) {
        restrictedTriggerers.clear();
        restrictedTargets.clear();
        ignoredPlayers.clear();

        if (!tag.contains("triggerers")) {
            return;
        }

        for (String uuid : tag.getCompound("triggerers").getAllKeys()) {
            restrictedTriggerers.add(UUID.fromString(uuid));
        }
        for (String uuid : tag.getCompound("targets").getAllKeys()) {
            restrictedTargets.add(UUID.fromString(uuid));
        }
        for (String uuid : tag.getCompound("ignoredPlayers").getAllKeys()) {
            ignoredPlayers.add(UUID.fromString(uuid));
        }
        if (tag.contains("master", Tag.TAG_INT_ARRAY)) {
            master = tag.getUUID("master");
            ignoredPlayers.add(master);
        }
        seeingDistance = tag.getInt("seeingDistance");

        if (tag.contains("triggerType")) {
            String triggerType1 = tag.getString("triggerType");
            triggerType = TargetingType.valueOf(triggerType1);
        }
        if (tag.contains("targetType")) {
            String targetType1 = tag.getString("targetType");
            targetType = TargetingType.valueOf(targetType1);
        }
        if (tag.contains("mutex")) {
            mutex = DyeColor.byId(tag.getInt("mutex"));
        }

        triggered = tag.getBoolean("triggered");
        priority = tag.getInt("priority");

        if (tag.contains("effects")) {
            ListTag effectsListTag = tag.getList("effects", Tag.TAG_COMPOUND);
            for (int i = 0; i < effectsListTag.size(); i++) {
                effects.add(new ArsenalEffect(effectsListTag.getCompound(i)));
            }
        }
        if (tag.contains("burst")) {
            burst = new Burst(tag.getCompound("burst"));
        }

        if (DEBUG) {
            triggerType = TargetingType.WAS_HIT;
            targetType = TargetingType.HOSTILE_NEARBY;
            mutex = DyeColor.BLACK;
            effects.add(new ArsenalEffect(ArsenalEffectRegistry.CAMOUFLAGE, Set.of("test"), Set.of("test"), true));
            burst = new Burst(BurstRegistry.BASE, 0);
        }

    }
}
