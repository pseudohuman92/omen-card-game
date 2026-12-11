package com.visitor.sets.base;

import com.visitor.game.events.TypedFacts;
import com.visitor.game.events.TypedObserver;

import com.visitor.card.Card;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;

/** Allied unit sacrifice grants temporary essence, capped at three times per turn. */
public final class EconomyofSouls extends Asset {
    private int lastTurn = Integer.MIN_VALUE;
    private int triggersThisTurn = 0;

    public EconomyofSouls(Game game, UUID owner) {
        super(game, "Economy of Souls", 2, new CounterMap<>(PURPLE, 2),
                "Whenever you sacrifice an allied unit, gain {1} this turn. This ability triggers at most three times each turn.", owner);
        addObserver(TypedObserver.lifecycle(this, TypedFacts.CardEnteredPlay.class,
                fact -> fact.cardId().equals(getId()),
                fact -> { lastTurn = Integer.MIN_VALUE; triggersThisTurn = 0; }));
        addObserver(TypedObserver.on(this, TypedFacts.CardSacrificed.class,
                event -> {
                    if (zone != Base.Zone.Play || !event.wasUnit() || !controller.equals(event.before().controllerId()))
                        return false;
                    int turn = game.currentGlobalTurn();
                    if (turn != lastTurn) {
                        lastTurn = turn;
                        triggersThisTurn = 0;
                    }
                    return triggersThisTurn < 3;
                },
                event -> {
                    int turn = game.currentGlobalTurn();
                    if (turn != lastTurn) {
                        lastTurn = turn;
                        triggersThisTurn = 0;
                    }
                    triggersThisTurn++;
                    game.addEnergy(controller, 1, true);
                }));
    }
}
