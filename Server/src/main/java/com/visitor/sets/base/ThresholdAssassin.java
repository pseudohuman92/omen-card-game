package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.*;

public class ThresholdAssassin extends Unit {
    private final Set<UUID> deadlyAlliesDiedThisTurn = new HashSet<>();

    public ThresholdAssassin(Game game, UUID owner) {
        super(game, "Threshold Assassin",
                1, new CounterMap<>(PURPLE, 1),
                "Transform: Two enemy units are killed in combat by allied units with Deadly while this unit is in play. Transform into Sworn Executioner.",
                1, 1,
                owner, Card.Keyword.Deadly);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Assassin);
        addIntrinsicKeyword(Keyword.Transform, false);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.TurnStarted.class, event -> true, event -> deadlyAlliesDiedThisTurn.clear()));
        addObserver(TypedObserver.lifecycle(this, TypedFacts.TurnEnded.class, event -> true, event -> deadlyAlliesDiedThisTurn.clear()));
        addObserver(TypedObserver.on(this, TypedFacts.CardDied.class, event -> controller.equals(event.before().controllerId())
                        && event.hadCombatAbility(Card.Keyword.Deadly), event -> deadlyAlliesDiedThisTurn.add(event.cardId())));
        addObserver(TypedObserver.on(this, TypedFacts.CardDied.class, event -> {
                    if (zone != Base.Zone.Play || getTransformProgress().isTransformed()) return false;
                    Card victim = game.getCard(event.cardId());
                    if (victim == null || !victim.hasType(CardType.Unit) || controller.equals(victim.controller)) return false;
                    UUID killerId = event.combatKillerId();
                    if (killerId == null) return false;
                    Card killer = game.getCard(killerId);
                    if (killer == null || !controller.equals(killer.controller)) return false;
                    return killer.hasKeyword(Card.Keyword.Deadly) || deadlyAlliesDiedThisTurn.contains(killerId);
                }, event -> {
                    getTransformProgress().creditEvent(1);
                    if (getTransformProgress().reached(2))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.ThresholdAssassin", "base.SwornExecutioner"));
                }));
    }

    @Override public void leavePlay() {
        deadlyAlliesDiedThisTurn.clear();
        super.leavePlay();
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new SwornExecutioner(game, controller);
    }
}
