package gollorum.signpost.blockpartdata.types;

import gollorum.signpost.interactions.InteractionInfo;
import gollorum.signpost.minecraft.block.PostBlock;
import gollorum.signpost.minecraft.block.tiles.PostTile;
import gollorum.signpost.minecraft.gui.PaintPostGui;
import gollorum.signpost.minecraft.gui.SignGui;
import gollorum.signpost.minecraft.items.Brush;
import gollorum.signpost.minecraft.utils.CoordinatesUtil;
import gollorum.signpost.minecraft.utils.Texture;
import gollorum.signpost.security.WithOwner;
import gollorum.signpost.utils.BlockPart;
import gollorum.signpost.utils.BlockPartMetadata;
import gollorum.signpost.utils.math.geometry.AABB;
import gollorum.signpost.utils.math.geometry.Intersectable;
import gollorum.signpost.utils.math.geometry.Ray;
import gollorum.signpost.utils.math.geometry.Vector3;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Collection;
import java.util.Collections;

public class PostBlockPart implements BlockPart<PostBlockPart> {

    private static final int maxSignCount = 10;

    private static final AABB BOUNDS = new AABB(
        new Vector3(-2, -8, -2),
        new Vector3(2, 8, 2)
    ).map(CoordinatesUtil::voxelToLocal);

    public static final BlockPartMetadata<PostBlockPart> METADATA = new BlockPartMetadata<>(
        "Post",
        (post, compound, provider) -> compound.put("texture", Texture.CompundSerializer.encode(post.texture, provider)),
        (compound, provider) -> new PostBlockPart(Texture.readFrom(compound.get("texture"), provider)),
        PostBlockPart.class
    );

    private Texture texture;

    public PostBlockPart(Texture texture) {
        setTexture(texture);
    }

    public void setTexture(Texture texture){
        this.texture = texture;
    }

    public Texture getTexture() {
        return texture;
    }

    @Override
    public Intersectable<Ray, Float> getIntersection() { return BOUNDS; }

    @Override
    public InteractionResult interact(InteractionInfo info) {
        ItemStack heldItem = info.player.getItemInHand(info.hand);
        if(isValidSign(heldItem, info.player.registryAccess())) return attachSign(info, heldItem);
        else if(isBrush(heldItem)) return paint(info);
        else return InteractionResult.Ignored;
    }

    private InteractionResult attachSign(InteractionInfo info, ItemStack heldItem) {
        if (info.isRemote && info.tile.getParts().stream().filter(i -> i.blockPart instanceof SignBlockPart).count() < maxSignCount) {
            SignGui.display(
                info.tile,
                PostBlock.ModelType.from(info.player.getItemInHand(info.hand).getItem(), info.player.registryAccess()).get(),
                info.traceResult.hitPos,
                new ItemStack(heldItem.getItem(), 1)
            );
        }
        return InteractionResult.Accepted;
    }

    private InteractionResult paint(InteractionInfo info) {
        if(info.isRemote) {
            PaintPostGui.display(info.tile, this, info.traceResult.id);
        }
        return InteractionResult.Accepted;
    }

    private static boolean isValidSign(ItemStack itemStack, HolderLookup.Provider registryAccess) {
        if(itemStack == null || itemStack.getCount() < 1) return false;
        Item item = itemStack.getItem();
        return PostBlock.ModelType.from(item, registryAccess).isPresent();
    }

    private static boolean isBrush(ItemStack itemStack) {
        if(itemStack == null || itemStack.getCount() < 1) return false;
        Item item = itemStack.getItem();
        return item instanceof Brush;
    }

    @Override
    public BlockPartMetadata<PostBlockPart> getMeta() {
        return METADATA;
    }

    @Override
    public void writeTo(CompoundTag compound, HolderLookup.Provider provider) {
        METADATA.encode(compound, this, provider);
    }

    @Override
    public void readMutationUpdate(CompoundTag compound, BlockEntity tile, Player editingPlayer, HolderLookup.Provider provider) {
        setTexture(Texture.readFrom(compound.get("texture"), provider));
    }

    @Override
    public boolean hasThePermissionToEdit(WithOwner owner, Player player) { return true; }

    @Override
    public Collection<ItemStack> getDrops(PostTile tile) {
        return Collections.emptySet();
    }

    @Override
    public Collection<Texture> getAllTextures() {
        return Collections.singleton(getTexture());
    }

}
