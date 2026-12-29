package com.superawesomestuff.craft.enchanting;

/**
 * What a player remembers about Grapple: whether a rope has held them since they were last grounded. Until they are,
 * they can't charge another Grapple cast, whatever became of that hook. Every player implements it, and both sides work
 * it out the same way (see GrapplePlayerMixin).
 */
public interface GrappleRider {
	boolean superawesomecraft$roped();

	void superawesomecraft$setRoped();
}
