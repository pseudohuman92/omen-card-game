package com.visitor.sets.base;

import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.PendingTransform;
import com.visitor.game.parts.Base;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;

import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public class QuantumTechnician extends Unit {
    public QuantumTechnician(Game game, UUID owner) {
        super(game, "Quantum Technician", 3, new CounterMap<>(BLUE, 3),
                "{Use}: Gain {1} this turn.\n{B}{B}{B}{B}{B} - Gain {2} instead.\nTransform: You activate this unit's ability three times. Transform into Quantum Engineer.",
                2, 4, owner);
        addIntrinsicKeyword(com.visitor.card.Card.Keyword.Transform, false);
        subtypes.add(CardSubtype.Human);
        subtypes.add(CardSubtype.Technician);
        activatable.addActivatedAbility(new ActivatedAbility(game, this, 0, "{Use}: Gain {1} this turn.",
                () -> game.addEnergy(controller, game.getKnowledgeCount(controller, BLUE) >= 5 ? 2 : 1, true))
                .setDepleting().setSlow().onSuccessfulActivation(() -> {
                    if (zone != Base.Zone.Play || getTransformProgress().isTransformed()) return;
                    getTransformProgress().creditEvent(1);
                    if (getTransformProgress().reached(3))
                        game.enqueuePendingTransform(new PendingTransform(this,
                                "base.QuantumTechnician", "base.QuantumEngineer"));
                }));
    }

    @Override public com.visitor.card.Card createTransformDestination() {
        return new QuantumEngineer(game, controller);
    }

}
