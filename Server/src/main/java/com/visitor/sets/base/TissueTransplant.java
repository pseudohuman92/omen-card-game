package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.types.Spell;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import com.visitor.protocol.Types;
import com.visitor.protocol.Types.Knowledge;
import java.util.UUID;

import static com.visitor.game.IllegalGameActionException.require;

public final class TissueTransplant extends Spell {
    private int donatedAttack;
    private int donatedHealth;

    public TissueTransplant(Game game, UUID owner) {
        super(game, "Tissue Transplant", 3, new CounterMap<>(Knowledge.GREEN, 2),
                "Sacrifice an allied unit. Give another allied unit +Attack/+Health equal to the " +
                        "sacrificed unit's printed Attack and Health.", owner);
        playable.addPlayAdditionalConditions(() ->
                game.getAllFrom(controller, Base.Zone.Play, Predicates.isAllyUnit(controller)).size() >= 2);
        playable.addTargetSingleUnit(Base.Zone.Play, Predicates.isAllyUnit(controller), id -> {
            Card sacrificed = game.getCard(id);
            if (sacrificed == null || sacrificed.zone != Base.Zone.Play || !sacrificed.controller.equals(controller)) return;
            donatedAttack = sacrificed.damagable.getPrintedAttack();
            donatedHealth = sacrificed.damagable.getPrintedHealth();
            game.destroy(id);
        }, "Choose a friendly unit to sacrifice.", true);
        playable.addTargetSingleUnit(Base.Zone.Play, Predicates.isAllyUnit(controller), id -> {
            Card recipient = game.getCard(id);
            if (recipient != null && recipient.zone == Base.Zone.Play && recipient.controller.equals(controller))
                recipient.addAttackAndHealth(donatedAttack, donatedHealth, false);
        }, "Choose a different friendly unit to receive its printed stats.", false);
    }

    @Override public void validatePlayableTargets(Arraylist<Types.TargetSelection> targets) {
        super.validatePlayableTargets(targets);
        require(targets.size() == 2 && targets.get(0).getTargetsCount() == 1
                        && targets.get(1).getTargetsCount() == 1
                        && !targets.get(0).getTargets(0).equals(targets.get(1).getTargets(0)),
                "Sacrifice and recipient must be different units");
    }
}
