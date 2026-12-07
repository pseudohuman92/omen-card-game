package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.Card.Keyword;
import com.visitor.card.Card.CardSubtype;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.types.Asset;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.BLUE;
public final class ProbabilityEngine extends Asset {
 public ProbabilityEngine(Game game, UUID owner) {
  super(game, "Probability Engine", 2, new CounterMap<>(BLUE, 2),
   "{1}, {Use}: Forecast 1.\nTransform: At the end of your turn, if you have completed a Forecast that inspected at least one card on three of your turns while this Asset is in play, transform into Oracle of Singularity.", owner);
  addKeyword(Keyword.Transform, false);
  activatable.addActivatedAbility(new ActivatedAbility(game, this, 1, text,
   () -> game.forecast(controller, 1)).setDepleting().setSlow());
 }

    @Override public Card createTransformDestination() {
        return new OracleofSingularity(game, controller);
    }
}