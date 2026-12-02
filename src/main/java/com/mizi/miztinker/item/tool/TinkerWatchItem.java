package com.mizi.miztinker.item.tool;

import com.mizi.miztinker.client.watch.TinkerWatchClientExtension;
import com.mizi.miztinker.item.tool.until.ToolDefinitions;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;

import java.util.function.Consumer;

public class TinkerWatchItem extends ModifiableItem {
    public TinkerWatchItem(Properties properties) { super(properties, ToolDefinitions.TINKER_WATCH); }

    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(TinkerWatchClientExtension.INSTANCE);
    }
}
