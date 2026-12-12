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

import static com.visitor.card.Card.Keyword.*;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/**
 * @author pseudo
 */
public class DirectorateApexRig extends Unit {

    public DirectorateApexRig(Game game, UUID owner) {
        super(game, "Directorate Apex Rig",
                6, new CounterMap(YELLOW, 4),
                "Command 3: This unit gains +2{A}/+2{H}.\nCommand 5: Other allied units gain +1{A}/+1{H}.",
                5, 5, 4,
                owner, Trample);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Champion);
        addIntrinsicKeyword(Command, false);
    }

    private int otherReadyAllies() {
        return game.getAllFrom(controller, Base.Zone.Play, candidate -> candidate instanceof Card
                && candidate != this && ((Card) candidate).hasType(CardType.Unit)
                && !((Card) candidate).isDepleted()).size();
    }

    private int commandBonusFor(Card target) {
        if (zone != Base.Zone.Play || target == null || target.zone != Base.Zone.Play
                || !controller.equals(target.controller) || !target.hasType(CardType.Unit)) return 0;
        int ready = otherReadyAllies();
        if (target == this) return ready >= 3 ? 2 : 0;
        return ready >= 5 ? 1 : 0;
    }

    @Override public int getContinuousAttackBonusFor(Card target) { return commandBonusFor(target); }
    @Override public int getContinuousHealthBonusFor(Card target) { return commandBonusFor(target); }
}
