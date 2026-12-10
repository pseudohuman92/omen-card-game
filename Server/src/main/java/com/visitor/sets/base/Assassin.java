package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.*;

public class Assassin extends Unit {
    private final Set<UUID> deadlyAlliesDiedThisTurn = new HashSet<>();

    public Assassin(Game game, UUID owner) {
        super(game, "Assassin",
                1, new CounterMap<>(PURPLE, 1),
                "Transform: Two enemy units are killed in combat by allied units with Deadly while this unit is in play. Transform into Deathbringer.",
                1, 1,
                owner, Card.Keyword.Deadly);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Assassin);
        addIntrinsicKeyword(Keyword.Transform, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_Start,
                event -> true,
                event -> deadlyAlliesDiedThisTurn.clear()));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Turn_End,
                event -> true,
                event -> deadlyAlliesDiedThisTurn.clear()));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                event -> event.data.get(0) instanceof Card
                        && controller.equals(((Card) event.data.get(0)).controller)
                        && event.hadCombatAbility(Card.Keyword.Deadly),
                event -> deadlyAlliesDiedThisTurn.add(((Card) event.data.get(0)).getId())));
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Death,
                event -> {
                    if (zone != Base.Zone.Play || getTransformProgress().isTransformed()) return false;
                    Card victim = (Card) event.data.get(0);
                    if (victim == null || !victim.hasType(CardType.Unit) || controller.equals(victim.controller)) return false;
                    UUID killerId = event.getCombatKillerId();
                    if (killerId == null) return false;
                    Card killer = game.getCard(killerId);
                    if (killer == null || !controller.equals(killer.controller)) return false;
                    return killer.hasKeyword(Card.Keyword.Deadly) || deadlyAlliesDiedThisTurn.contains(killerId);
                },
                event -> {
                    getTransformProgress().creditEvent(1);
                    if (getTransformProgress().reached(2))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.Assassin", "base.Deathbringer"));
                }));
    }

    @Override public void leavePlay() {
        deadlyAlliesDiedThisTurn.clear();
        super.leavePlay();
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new Deathbringer(game, controller);
    }
}
