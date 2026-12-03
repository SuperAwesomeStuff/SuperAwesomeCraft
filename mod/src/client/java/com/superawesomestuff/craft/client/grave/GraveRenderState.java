package com.superawesomestuff.craft.client.grave;

import com.superawesomestuff.craft.grave.GraveBlockEntity;
import com.superawesomestuff.craft.grave.GraveCause;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.item.ItemStack;

/** What {@link GraveRenderer} needs to draw one grave this frame. */
public class GraveRenderState extends BlockEntityRenderState {
	public RenderType skinRenderType = PlayerSkinRenderCache.DEFAULT_PLAYER_SKIN_RENDER_TYPE;
	public boolean slim;
	public float yaw;
	public boolean onBack = true;
	public float lowered;
	public GraveCause cause = GraveCause.NONE;
	public long seed;
	public boolean inSnow;
	public int arrows;
	public int stingers;
	/** Multiplies the skin's colour: charred, withered, frozen. -1 for none. */
	public int tint = -1;
	public final ItemStack[] worn = new ItemStack[GraveBlockEntity.WORN];
	public final ItemStackRenderState rightHand = new ItemStackRenderState();
	public final ItemStackRenderState leftHand = new ItemStackRenderState();
	/** Something stuck in the body: a dripstone tip, or slime or magma cubes. */
	public final ItemStackRenderState stuck = new ItemStackRenderState();
	public final ItemStackRenderState snow = new ItemStackRenderState();
	public final GravePose pose = new GravePose();
	/** Where each held item fell, relative to the grave block's floor corner. */
	public final Spot rightSpot = new Spot(), leftSpot = new Spot();

	public static final class Spot {
		public float x, y, z, spin, tilt;
	}
}
