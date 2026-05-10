package gollorum.signpost.minecraft.items;

import gollorum.signpost.minecraft.block.PostBlock;
import net.minecraft.world.item.BlockItem;

public abstract class PostItem extends BlockItem {

    protected PostItem(PostBlock block, Properties properties) {
        super(block, properties);
    }

}
