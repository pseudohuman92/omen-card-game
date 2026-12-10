/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.*;

/**
 * @author pseudo
 */
public class Sentry extends Unit {

    public Sentry(Game game, UUID owner) {
        super(game, "Sentry",
                1, new CounterMap(YELLOW, 1),
                "Command 2: This unit gains +1{A}/+1{H}.",
                1, 1, 1,
                owner);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Sentry);
        addIntrinsicKeyword(Keyword.Command, false);
    }

    private boolean commandsSelf(Card target) {
        if (zone != Base.Zone.Play || target != this) return false;
        return game.getAllFrom(controller, Base.Zone.Play, candidate -> candidate instanceof Card
                && candidate != this && ((Card) candidate).hasType(CardType.Unit)
                && !((Card) candidate).isDepleted()).size() >= 2;
    }

    @Override public int getContinuousAttackBonusFor(Card target) { return commandsSelf(target) ? 1 : 0; }
    @Override public int getContinuousHealthBonusFor(Card target) { return commandsSelf(target) ? 1 : 0; }
}
