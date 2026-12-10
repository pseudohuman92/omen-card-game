package com.visitor.sets.base;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.types.Unit;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.UUID;
import static com.visitor.protocol.Types.Knowledge.PURPLE;
public final class CreditorofSouls extends Unit {
    public CreditorofSouls(Game game, UUID owner) {
        super(game, "Creditor of Souls", 4, new CounterMap<>(PURPLE, 3),
                "When this unit enters play, your opponent loses 3{H} and you gain 3{H}.",
                5, 5, owner);
        subtypes.add(CardSubtype.Demon);
        subtypes.add(CardSubtype.Collector);
        addIntrinsicPrintedKeyword(Keyword.Debt, 4);
        addIntrinsicKeyword(Keyword.Drain, false);
        addIntrinsicKeyword(Keyword.Trample, false);
        triggering.addEventChecker(EventChecker.of(game, this, Event.EventType.Enter_Play,
                event -> zone == Base.Zone.Play && event.data.get(0) == this,
                event -> {
                    game.loseHealth(game.getOpponentId(controller), 3);
                    game.gainHealth(controller, 3);
                }));
    }
}
