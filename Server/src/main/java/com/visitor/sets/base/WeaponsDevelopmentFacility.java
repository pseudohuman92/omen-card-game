package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.TransformSupport;
import com.visitor.card.dsl.TriggerDsl;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;

import java.util.UUID;

public final class WeaponsDevelopmentFacility extends Asset {
    private final TransformSupport.MultiTurnTransformTracker transformTracker;

    public WeaponsDevelopmentFacility(Game game, UUID owner) {
        super(game, "Clandestine Ordnance Shop", 2, KnowledgeCost.red(2),
                "{1}, {Use}: Deal 1 damage to your opponent.\nTransform: At the end of your turn, if you have dealt damage to your opponent on three of your turns while this Asset is in play, transform into Doomsday Arsenal.", owner);
        addIntrinsicKeyword(Keyword.Transform, false);
        Ability.slow(this, 1, "{1}, {Use}: Deal 1 damage to your opponent.")
                .depleting()
                .effect(() -> game.dealDamage(getId(), game.getOpponentId(controller), 1))
                .register();
        this.transformTracker = TransformSupport.trackQualifiedTurns(this, 3, DoomsdayArsenal.class, tracker ->
                TriggerDsl.onDamageInPlay(this,
                        fact -> !getTransformProgress().isTransformed()
                                && game.isControllerTurn(controller)
                                && game.getCard(fact.sourceCardId()) != null
                                && fact.sourceControllerId().equals(controller)
                                && fact.targetId().equals(game.getOpponentId(controller))
                                && fact.actualAmount() > 0,
                        fact -> tracker.creditCurrentTurn()));
    }

    public boolean discardUnbankedCurrentTurn() {
        return transformTracker.discardUnbankedCurrentTurn();
    }

    @Override public Card createTransformDestination() {
        return new DoomsdayArsenal(game, controller);
    }
}