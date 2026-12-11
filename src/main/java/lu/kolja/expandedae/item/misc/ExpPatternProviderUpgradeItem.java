package lu.kolja.expandedae.item.misc;

import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.networking.CableBusBlockEntity;
import appeng.parts.AEBasePart;
import appeng.parts.crafting.PatternProviderPart;
import lu.kolja.expandedae.definition.ExpBlockEntities;
import lu.kolja.expandedae.definition.ExpBlocks;
import lu.kolja.expandedae.definition.ExpItems;
import lu.kolja.expandedae.item.abstracts.UpgradeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ExpPatternProviderUpgradeItem extends UpgradeItem {
    public ExpPatternProviderUpgradeItem(Properties pProperties) {
        super(pProperties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag tooltipFlag) {
        tooltip.add(Component.translatable("item.expandedae.upgrade.tooltip",
                        "a Pattern Provider to an Expanded Pattern Provider")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, tooltipFlag);
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        var pos = context.getClickedPos();
        var world = context.getLevel();
        var entity = world.getBlockEntity(pos);
        if (entity != null) {
            var ctx = new BlockPlaceContext(context);
            var tClazz = entity.getClass();
            if (tClazz == PatternProviderBlockEntity.class) {

                var originState = world.getBlockState(pos);

                var state = ExpBlocks.EXP_PATTERN_PROVIDER.block().getStateForPlacement(ctx);
                if (state == null) {
                    return InteractionResult.PASS;
                }
                for (var sp : originState.getValues().entrySet()) {
                    var pt = sp.getKey();
                    var va = sp.getValue();
                    try {
                        if (state.hasProperty(pt)) {
                            state = state.<Comparable, Comparable>setValue((Property) pt, va);
                        }
                    } catch (Exception ignore) {
                        // NO-OP
                    }
                }

                BlockEntityType<?> tileType = ExpBlockEntities.EXP_PATTERN_PROVIDER.get();
                BlockEntity te = tileType.create(pos, state);
                replaceTile(world, pos, entity, te, state);
                context.getItemInHand().shrink(1);
                return InteractionResult.CONSUME;

            } else if (entity instanceof CableBusBlockEntity cable) {
                Vec3 hitVec = context.getClickLocation();
                Vec3 hitInBlock = new Vec3(hitVec.x - pos.getX(), hitVec.y - pos.getY(), hitVec.z - pos.getZ());
                var part = cable.getCableBus().selectPartLocal(hitInBlock).part;
                if (part instanceof AEBasePart basePart
                        && (part.getClass() == PatternProviderPart.class)) {
                    var side = basePart.getSide();
                    var contents = new CompoundTag();

                    var partItem = ExpItems.EXP_PATTERN_PROVIDER_PART.asItem();

                    part.writeToNBT(contents, world.registryAccess());
                    var p = cable.replacePart(partItem, side, context.getPlayer(), null);
                    if (p != null) {
                        stripGridNodeData(contents);
                        p.readFromNBT(contents, world.registryAccess());
                    }
                } else {
                    return InteractionResult.PASS;
                }
                context.getItemInHand().shrink(1);
                return InteractionResult.sidedSuccess(world.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    private static void stripGridNodeData(CompoundTag contents) {
        if (!contents.contains("gn", Tag.TAG_COMPOUND)) {
            return;
        }
        // AE2 resets and destroys the part's GridNode if saved service data (e.g. "e") differs from null,
        // breaking the internal CableBus connection created by replacePart(). Keep only owner id ("p").
        var gn = contents.getCompound("gn");
        if (gn.contains("p", Tag.TAG_INT)) {
            var preserved = new CompoundTag();
            preserved.putInt("p", gn.getInt("p"));
            contents.put("gn", preserved);
        } else {
            contents.remove("gn");
        }
    }
}
