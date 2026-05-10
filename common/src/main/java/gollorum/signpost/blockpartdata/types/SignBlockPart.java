package gollorum.signpost.blockpartdata.types;

import gollorum.signpost.blockpartdata.Overlay;
import gollorum.signpost.interactions.InteractionInfo;
import gollorum.signpost.minecraft.block.PostBlock;
import gollorum.signpost.minecraft.block.tiles.PostTile;
import gollorum.signpost.minecraft.config.IConfig;
import gollorum.signpost.minecraft.gui.PaintSignGui;
import gollorum.signpost.minecraft.gui.RequestSignGui;
import gollorum.signpost.minecraft.items.Brush;
import gollorum.signpost.networking.PacketHandler;
import net.minecraft.server.level.ServerPlayer;
import gollorum.signpost.minecraft.utils.Texture;
import gollorum.signpost.security.WithOwner;
import gollorum.signpost.utils.*;
import gollorum.signpost.utils.math.Angle;
import gollorum.signpost.utils.math.geometry.Intersectable;
import gollorum.signpost.utils.math.geometry.Ray;
import gollorum.signpost.utils.math.geometry.TransformedBox;
import gollorum.signpost.utils.math.geometry.Vector3;
import gollorum.signpost.utils.serialization.CompoundSerializable;
import gollorum.signpost.utils.serialization.ItemStackSerializer;
import gollorum.signpost.utils.serialization.OptionalCompoundSerializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Optional;

public abstract class SignBlockPart<Self extends SignBlockPart<Self>> implements BlockPart<Self> {

    protected static final class CoreData {
        public AngleProvider angleProvider;
        public boolean flip;
        public Texture mainTexture;
        public Texture secondaryTexture;
        public Optional<Overlay> overlay;
        public int color;
        public PostBlock.ModelType modelType;
        public ItemStack itemToDropOnBreak;
        public boolean isLocked;

        public CoreData(
            AngleProvider angleProvider,
            boolean flip,
            Texture mainTexture,
            Texture secondaryTexture,
            Optional<Overlay> overlay,
            int color,
            PostBlock.ModelType modelType,
            ItemStack itemToDropOnBreak,
            boolean isLocked
        ) {
            this.angleProvider = angleProvider;
            this.flip = flip;
            this.mainTexture = mainTexture;
            this.secondaryTexture = secondaryTexture;
            this.overlay = overlay;
            this.color = color;
            this.modelType = modelType;
            this.itemToDropOnBreak = itemToDropOnBreak;
            this.isLocked = isLocked;
        }

        public CoreData copy() {
            return new CoreData(
                angleProvider, flip, mainTexture, secondaryTexture, overlay, color, modelType, itemToDropOnBreak, isLocked
            );
        }

        public static final Serializer SERIALIZER = new Serializer();
        public static final class Serializer implements CompoundSerializable<CoreData> {
            private Serializer(){}
            @Override
            public void encode(CompoundTag compound, CoreData coreData, HolderLookup.Provider provider) {
                compound.put("Angle", AngleProvider.CompoundSerializer.encode(coreData.angleProvider, provider));
                compound.putBoolean("Flip", coreData.flip);
                compound.put("Texture", Texture.CompundSerializer.encode(coreData.mainTexture, provider));
                compound.put("TextureDark", Texture.CompundSerializer.encode(coreData.secondaryTexture, provider));
                compound.put("Overlay", Overlay.CompoundSerializer.optional().encode(coreData.overlay, provider));
                compound.putInt("Color", coreData.color);

                compound.put("ItemToDropOnBreak", ItemStackSerializer.Compound.encode(coreData.itemToDropOnBreak, provider));
                compound.putString("ModelType", coreData.modelType.name);
                compound.putBoolean("IsLocked", coreData.isLocked);
            }

            @Override
            public boolean isContainedIn(CompoundTag compound) {
                return compound.contains("Angle")
                    && compound.contains("Flip")
                    && compound.contains("Texture")
                    && compound.contains("TextureDark")
                    && compound.contains("Overlay")
                    && compound.contains("Color")
                    && compound.contains("ItemToDropOnBreak")
                    && compound.contains("IsLocked");
            }

            @Override
            public CoreData decode(CompoundTag compound, HolderLookup.Provider provider) {
                return new CoreData(
                    AngleProvider.fetchFrom(compound.getCompound("Angle"), provider),
                    compound.getBoolean("Flip"),
                    Texture.readFrom(compound.get("Texture"), provider),
                    Texture.readFrom(compound.get("TextureDark"), provider),
                    Overlay.CompoundSerializer.optional().decode(compound.getCompound("Overlay"), provider),
                    compound.getInt("Color"),
                    PostBlock.ModelType.getByName(compound.getString("ModelType"), true)
                        .orElseThrow(() -> new RuntimeException("Tried to load sign post model type " + compound.getString("ModelType") +
                            ", but it hasn't been registered. @Dev: You have to call Post.ModelType.register")),
                    ItemStackSerializer.Compound.decode(compound.getCompound("ItemToDropOnBreak"), provider),
                   compound.getBoolean("IsLocked")
                );
            }
        }
    }

    public static Angle pointingAt(BlockPos block, BlockPos target) {
        BlockPos diff = target.subtract(block);
        return Angle.between(diff.getX(), diff.getZ(), 1, 0);
    }

    protected CoreData coreData;

    protected TransformedBox transformedBounds;

    protected SignBlockPart(CoreData coreData) {
        this.coreData = coreData;
        setAngle(coreData.angleProvider);
        setTextures(coreData.mainTexture, coreData.secondaryTexture);
        setOverlay(coreData.overlay);
        setFlip(coreData.flip);
    }

    public void setAngle(AngleProvider angleProvider) {
        coreData.angleProvider = angleProvider;
        regenerateTransformedBox();
    }

    protected abstract NameProvider[] getNameProviders();

    @Override public void attachTo(PostTile tile) {
        // No-op: signs no longer subscribe to waystone update events.
    }

    public void setFlip(boolean flip) {
        coreData.flip = flip;
        setTextures(coreData.mainTexture, coreData.secondaryTexture);
        setOverlay(coreData.overlay);
        regenerateTransformedBox();
    }

    public void setColor(int color) {
        coreData.color = color;
    }

    public void setItemToDropOnBreak(ItemStack itemToDropOnBreak) {
        coreData.itemToDropOnBreak = itemToDropOnBreak;
    }

    private void setModelType(PostBlock.ModelType modelType) {
        coreData.modelType = modelType;
    }

    public ItemStack getItemToDropOnBreak() { return coreData.itemToDropOnBreak; }

    public boolean isFlipped() { return coreData.flip; }

    public int getColor() { return coreData.color; }

    public PostBlock.ModelType getModelType() { return coreData.modelType; }

    public boolean isLocked() { return coreData.isLocked; }

    public boolean hasThePermissionToEdit(WithOwner tile, @Nullable Player player) {
        return !(tile instanceof WithOwner.OfSignpost) || !coreData.isLocked || player == null
            || ((WithOwner.OfSignpost)tile).getSignpostOwner().map(o -> o.id.equals(player.getUUID())).orElse(true)
            || player.hasPermissions(IConfig.IServer.getInstance().permissions().editLockedSignCommandPermissionLevel());
    }

    private void setTextures(Texture texture, Texture textureDark) {
        coreData.mainTexture = texture;
        coreData.secondaryTexture = textureDark;
    }

    public Texture getMainTexture() { return coreData.mainTexture; }
    public Texture getSecondaryTexture() { return coreData.secondaryTexture; }

    public void setMainTexture(Texture tex) {
        coreData.mainTexture = tex;
    }
    public void setSecondaryTexture(Texture tex) {
        coreData.secondaryTexture = tex;
    }

    private void setOverlay(Optional<Overlay> overlay) {
        coreData.overlay = overlay;
    }

    public Optional<Overlay> getOverlay() { return coreData.overlay; }

    protected abstract void regenerateTransformedBox();

    @Override
    public Intersectable<Ray, Float> getIntersection() {
        return transformedBounds;
    }

    @Override
    public InteractionResult interact(InteractionInfo info) {
        ItemStack heldItem = info.player.getItemInHand(info.hand);
        if (!info.isRemote) {
            if(holdsAngleTool(info)) {
                if(info.player.isCrouching()) {
                    // Crouch + wrench: quick-flip (no GUI needed for this common operation).
                    setFlip(!isFlipped());
                    notifyFlipChanged(info);
                } else if(info.player instanceof ServerPlayer serverPlayer) {
                    // Wrench right-click: open the SignGui to edit label, materials, rotation, etc.
                    PacketHandler.getInstance().sendToPlayer(
                        serverPlayer,
                        new RequestSignGui.Package(info.getTilePartInfo())
                    );
                }
            }
        } else if(isBrush(heldItem))
            paint(info);
        return InteractionResult.Accepted;
    }

    private boolean holdsAngleTool(InteractionInfo info) {
        ItemStack itemStack = info.player.getItemInHand(info.hand);
        return !itemStack.isEmpty() && PostTile.isAngleTool(itemStack.getItem());
    }

    private static boolean isBrush(ItemStack itemStack) {
        if(itemStack == null || itemStack.getCount() < 1) return false;
        Item item = itemStack.getItem();
        return item instanceof Brush;
    }

    private InteractionResult paint(InteractionInfo info) {
        if(info.isRemote) {
            PaintSignGui.display(info.tile, (Self)this, info.traceResult.id);
        }
        return InteractionResult.Accepted;
    }

    protected void notifyAngleChanged(InteractionInfo info) {
        CompoundTag compound = new CompoundTag();
        compound.put("Angle", AngleProvider.CompoundSerializer.encode(coreData.angleProvider, info.player.registryAccess()));
        info.mutationDistributor.accept(compound);
    }

    protected void notifyTextureChanged(InteractionInfo info) {
        CompoundTag compound = new CompoundTag();
        compound.put("Texture", Texture.CompundSerializer.encode(coreData.mainTexture, info.player.registryAccess()));
        compound.put("TextureDark", Texture.CompundSerializer.encode(coreData.secondaryTexture, info.player.registryAccess()));
        info.mutationDistributor.accept(compound);
    }

    protected void notifyFlipChanged(InteractionInfo info) {
        CompoundTag compound = new CompoundTag();
        compound.putBoolean("Flip", coreData.flip);
        info.mutationDistributor.accept(compound);
    }

    @Override
    public void readMutationUpdate(CompoundTag compound, BlockEntity tile, @Nullable Player editingPlayer, HolderLookup.Provider provider) {
        if(compound.contains("CoreData")) compound = compound.getCompound("CoreData");
        if(compound.contains("Angle"))
            setAngle(AngleProvider.fetchFrom(compound.getCompound("Angle"), provider));

        boolean updateTextures = false;
        if(compound.contains("Texture")) {
            coreData.mainTexture = Texture.readFrom(compound.get("Texture"), provider);
            updateTextures = true;
        }
        if(compound.contains("TextureDark")){
            coreData.secondaryTexture = Texture.readFrom(compound.get("TextureDark"), provider);
            updateTextures = true;
        }
        if(updateTextures) setTextures(coreData.mainTexture, coreData.secondaryTexture);

        if(compound.contains("Flip")) setFlip(compound.getBoolean("Flip"));
        if(compound.contains("Color")) setColor(compound.getInt("Color"));
        if(compound.contains("ItemToDropOnBreak")) {
            setItemToDropOnBreak(ItemStackSerializer.Compound.decode(compound.getCompound("ItemToDropOnBreak"), provider));
        }
        if(compound.contains("ModelType"))
            PostBlock.ModelType.getByName(compound.getString("ModelType"), true).ifPresent(this::setModelType);

        OptionalCompoundSerializer<Overlay> overlaySerializer = Overlay.CompoundSerializer.optional();
        if(compound.contains("Overlay"))
            setOverlay(overlaySerializer.decode(compound.getCompound("Overlay"), provider));

        if(compound.contains("IsLocked")) {
            if(editingPlayer == null || editingPlayer.level().isClientSide()
                || ((WithOwner.OfSignpost)tile).getSignpostOwner().map(owner -> editingPlayer.getUUID().equals(owner.id)).orElse(true)
                || editingPlayer.hasPermissions(IConfig.IServer.getInstance().permissions().editLockedSignCommandPermissionLevel()))
                coreData.isLocked = compound.getBoolean("IsLocked");
        }

        tile.setChanged();
    }

    @Override
    public Collection<ItemStack> getDrops(PostTile tile) {
        return Collections.singleton(coreData.itemToDropOnBreak);
    }

    private void dropOn(Level world, BlockPos pos) {
        if(!coreData.itemToDropOnBreak.isEmpty() && !world.isClientSide()) {
            ItemEntity itementity = new ItemEntity(
                world,
                pos.getX() + world.getRandom().nextFloat() * 0.5 + 0.25,
                pos.getY() + world.getRandom().nextFloat() * 0.5 + 0.25,
                pos.getZ() + world.getRandom().nextFloat() * 0.5 + 0.25,
                coreData.itemToDropOnBreak
            );
            itementity.setDefaultPickUpDelay();
            world.addFreshEntity(itementity);
        }
    }

    public AngleProvider getAngle() {
        return coreData.angleProvider;
    }

    public abstract Self copy();

    @Override
    public Collection<Texture> getAllTextures() {
        return Arrays.asList(getMainTexture(), getSecondaryTexture());
    }
}
