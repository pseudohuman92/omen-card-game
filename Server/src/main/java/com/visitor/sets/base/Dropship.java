package com.visitor.sets.base;

import static com.visitor.card.Card.Keyword.Evasive;
import static com.visitor.protocol.Types.Knowledge.YELLOW;

import com.visitor.card.dsl.Ability;
import com.visitor.card.dsl.Auras;
import com.visitor.card.dsl.KnowledgeCost;
import com.visitor.card.dsl.Queries;
import com.visitor.card.types.Unit;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import java.util.UUID;

public class Dropship extends Unit {
    public Dropship(Game game, UUID owner) {
        super(game, "Dropship", 4, KnowledgeCost.yellow(1),
                "{Y}{Y}{Y} - {2}: Create a Sentry.\nCommand 3: This unit gains +1{A}/+1{H}.",
                2, 4, 2, owner, Evasive);
        subtypes.add(CardSubtype.Machine);
        subtypes.add(CardSubtype.Transport);
        addIntrinsicKeyword(Keyword.Command, false);
        Ability.slow(this, 2, "{Y}{Y}{Y} - {2}: Create a Sentry.")
                .knowledge(KnowledgeCost.yellow(3))
                .effect(() -> {
                    Sentry sentry = new Sentry(game, controller);
                    game.putTo(controller, sentry, Base.Zone.Play);
                    sentry.enterPlay();
                })
                .register();
        Auras.continuousStatBonus(
                this,
                () -> Queries.otherReadyAllyUnits(game, this) >= 3,
                (src, target) -> target == src,
                1, 1);
    }
}
