package com.valeriotor.beyondtheveil.tile;

import com.valeriotor.beyondtheveil.Registration;
import com.valeriotor.beyondtheveil.block.FlaskBlock;
import com.valeriotor.beyondtheveil.item.SurgeryIngredient;
import com.valeriotor.beyondtheveil.lib.BTVBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class FlaskBE extends BlockEntity {

    private FluidTank tank;
    private final LazyOptional<IFluidHandler> holder = LazyOptional.of(() -> tank);

    public static ItemStackHandler createStackHandler(FlaskBlock.FlaskShape size) {
        return new FlaskStackHandler(size);
    }

    private final ItemStackHandler stackHandler;
    private final LazyOptional<IItemHandler> stackHolder;
    public static final ModelProperty<ItemStack> STACK_PROPERTY = new ModelProperty<>();


    public FlaskBE(BlockPos pWorldPosition, BlockState pBlockState) {
        super(BTVBlockEntities.FLASK_BE.get(), pWorldPosition, pBlockState);
        FlaskBlock.FlaskShape size = ((FlaskBlock) pBlockState.getBlock()).shape;
        tank = getTankByFlaskType(size);
        stackHandler = createStackHandler(size);
        stackHolder = LazyOptional.of(() -> stackHandler);
    }

    public static FluidTank getTankByFlaskType(FlaskBlock.FlaskShape size) {
        return new FluidTank(size.getCapacity());
    }

    public FluidTank getTank() {
        return tank;
    }

    public ItemStackHandler getStackHandler() {
        return stackHandler;
    }

    /**
     * Server-Side only
     */
    public InteractionResult tryFillFromItem(Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit) {
        ItemStack itemStack = pPlayer.getItemInHand(pHand);

        if (itemStack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            if (itemStack.getItem() != Registration.SYRINGE.get()) {
                if (!pLevel.isClientSide) {
                    FluidUtil.interactWithFluidHandler(pPlayer, pHand, pLevel, pPos, pHit.getDirection());
                    setChanged();
                    if (level != null) {
                        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
                    }
                }
                return InteractionResult.SUCCESS;
            } else {
                if (!pLevel.isClientSide) {

                    IFluidHandlerItem syringe = itemStack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElseThrow();
                    if (!pPlayer.isShiftKeyDown()) {
                        if (syringe.fill(tank.drain(1, IFluidHandler.FluidAction.SIMULATE), IFluidHandler.FluidAction.SIMULATE) == 1) {
                            syringe.fill(tank.drain(1, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
                            setChanged();
                            if (level != null) {
                                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
                            }
                        }
                    } else {
                        if (tank.fill(syringe.drain(1, IFluidHandler.FluidAction.SIMULATE), IFluidHandler.FluidAction.SIMULATE) == 1) {
                            tank.fill(syringe.drain(1, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
                            //tank.fill(new FluidStack(Registration.SOURCE_FLUID_LIQUID_BLAZE_POWDER.get(), 5), IFluidHandler.FluidAction.EXECUTE);
                            setChanged();
                            if (level != null) {
                                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
                            }
                        }
                    }

                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.SUCCESS;
            }
        } else if (itemStack.getItem() == Registration.FORCEPS.get()) {
            if (!pLevel.isClientSide) {
                CompoundTag forcepsTag = itemStack.getOrCreateTag();
                if (!forcepsTag.contains("contained")) {
                    ItemStack extracted = stackHandler.extractItem(0, 1, true);
                    if (!extracted.isEmpty()) {
                        forcepsTag.put("contained", stackHandler.extractItem(0, 1, false).serializeNBT());
                        updateClient();
                    }
                } else {
                    ItemStack toInsert = ItemStack.of(forcepsTag.getCompound("contained"));
                    if (stackHandler.insertItem(0, toInsert, true).isEmpty()) {
                        stackHandler.insertItem(0, toInsert, false);
                        forcepsTag.remove("contained");
                        updateClient();
                    }
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.SUCCESS;
        } else if (itemStack.getItem() instanceof SurgeryIngredient) {
            if (!pLevel.isClientSide) {
                pPlayer.setItemInHand(pHand, stackHandler.insertItem(0, itemStack, false));
                setChanged();
                if (level != null) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.SUCCESS;
        } else if (itemStack.isEmpty()) {
            if (!pLevel.isClientSide) {
                pPlayer.setItemInHand(pHand, stackHandler.extractItem(0, 16, false));
                setChanged();
                if (level != null) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }

    private void updateClient() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        if (tag != null) {
            super.load(tag);
        }
        loadCommonData(tag);
    }

    private void loadCommonData(CompoundTag tag) {
        tank.readFromNBT(tag);
        if (tag.contains("stack")) {
            stackHandler.deserializeNBT(tag.getCompound("stack"));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveCommonData(tag);
    }

    private void saveCommonData(CompoundTag tag) {
        tank.writeToNBT(tag);
        tag.put("stack", stackHandler.serializeNBT());
    }

    @Override
    @NotNull
    public <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction facing) {
        if (capability == ForgeCapabilities.FLUID_HANDLER)
            return holder.cast();
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return stackHolder.cast();
        }
        return super.getCapability(capability, facing);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        loadCommonData(tag);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveCommonData(tag);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        if (pkt.getTag() != null) {
            load(pkt.getTag());
        }

        requestModelDataUpdate();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public @NotNull ModelData getModelData() {
        return ModelData.builder()
                .with(STACK_PROPERTY, stackHandler.getStackInSlot(0).copy())
                .build();
    }


    /**
     * Currently same as FluidTank. Later, it might combine FluidTank and ItemHandler so that it can check if there's
     * already a liquid when trying to add an item and viceversa, and the Flask will be able to contain both
     */
    public static class FlaskTank extends FluidTank {

        public FlaskTank(int capacity) {
            super(capacity);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return super.fill(resource, action);
        }
    }

    public static class FlaskStackHandler extends ItemStackHandler {

        private final FlaskBlock.FlaskShape size;

        public FlaskStackHandler(FlaskBlock.FlaskShape size) {
            this.size = size;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return size.allowsItems() && stack.getItem() instanceof SurgeryIngredient;
        }

        @Override
        public int getSlotLimit(int slot) {
            return size.allowsItems() ? 16 : 0;
        }
    }


}
