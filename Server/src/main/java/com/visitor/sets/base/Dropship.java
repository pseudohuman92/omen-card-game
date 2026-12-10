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
import com.visitor.card.containers.ActivatedAbility;

import java.util.UUID;

import static com.visitor.card.Card.Keyword.Evasive;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

/**
 * @author pseudo
 */
public class Dropship extends Unit {

    public Dropship(Game game, UUID owner) {
        super(game, "Dropship",
                4, new CounterMap(YELLOW, 1),
                "{Y}{Y}{Y} - {2}: Create a Sentry.\nCommand 3: This unit gains +1{A}/+1{H}.",
                2, 4, 2,
                owner, Evasive);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Transport);
        addIntrinsicKeyword(Keyword.Command, false);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 2, "{Y}{Y}{Y} - {2}: Create a Sentry.",
                () -> {
                    Sentry sentry = new Sentry(game, controller);
                    game.putTo(controller, sentry, Base.Zone.Play);
                    sentry.enterPlay();
                })
                .setKnowledgeRequirement(new CounterMap<>(YELLOW, 3)).setSlow());
    }

    private boolean commandsSelf(Card target) {
        if (zone != Base.Zone.Play || target != this) return false;
        return game.getAllFrom(controller, Base.Zone.Play, candidate -> candidate instanceof Card
                && candidate != this && ((Card) candidate).hasType(CardType.Unit)
                && !((Card) candidate).isDepleted()).size() >= 3;
    }

    @Override public int getContinuousAttackBonusFor(Card target) { return commandsSelf(target) ? 1 : 0; }
    @Override public int getContinuousHealthBonusFor(Card target) { return commandsSelf(target) ? 1 : 0; }
}
