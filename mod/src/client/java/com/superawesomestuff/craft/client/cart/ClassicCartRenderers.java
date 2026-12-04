package com.superawesomestuff.craft.client.cart;

import com.superawesomestuff.craft.cart.Carts;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.entity.state.MinecartRenderState;
import net.minecraft.client.renderer.entity.state.MinecartTntRenderState;
import net.minecraft.resources.Identifier;

/**
 * Classic minecarts (docs/season-1/getting-around/README.md#minecarts) draw like vanilla's, with a copper cart body.
 * The texture swap is in {@code ClassicCartTextureMixin}, keyed on these render states.
 */
public final class ClassicCartRenderers {
	public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("superawesomecraft", "textures/entity/minecart/classic_minecart.png");

	/** A render state for a classic cart. */
	public interface Classic {
	}

	public static final class State extends MinecartRenderState implements Classic {
	}

	public static final class TntState extends MinecartTntRenderState implements Classic {
	}

	private ClassicCartRenderers() {
	}

	public static void init() {
		EntityRendererRegistry.register(Carts.CLASSIC_MINECART, context -> new MinecartRenderer(context, ModelLayers.MINECART) {
			@Override
			public MinecartRenderState createRenderState() {
				return new State();
			}
		});
		EntityRendererRegistry.register(Carts.CLASSIC_CHEST_MINECART, context -> new MinecartRenderer(context, ModelLayers.CHEST_MINECART) {
			@Override
			public MinecartRenderState createRenderState() {
				return new State();
			}
		});
		EntityRendererRegistry.register(Carts.CLASSIC_HOPPER_MINECART, context -> new MinecartRenderer(context, ModelLayers.HOPPER_MINECART) {
			@Override
			public MinecartRenderState createRenderState() {
				return new State();
			}
		});
		EntityRendererRegistry.register(Carts.CLASSIC_FURNACE_MINECART, context -> new MinecartRenderer(context, ModelLayers.FURNACE_MINECART) {
			@Override
			public MinecartRenderState createRenderState() {
				return new State();
			}
		});
		EntityRendererRegistry.register(Carts.CLASSIC_TNT_MINECART, context -> new TntMinecartRenderer(context) {
			@Override
			public MinecartTntRenderState createRenderState() {
				return new TntState();
			}
		});
	}
}
