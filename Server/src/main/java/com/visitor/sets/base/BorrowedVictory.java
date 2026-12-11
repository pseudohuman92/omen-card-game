package com.visitor.sets.base;
import com.visitor.card.types.Ritual;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import com.visitor.helpers.Predicates;
import java.util.UUID;
import static com.visitor.card.Card.Keyword.Blitz;
import static com.visitor.protocol.Types.Knowledge.RED;
public final class BorrowedVictory extends Ritual {
    public BorrowedVictory(Game game, UUID owner) {
        super(game, "Burn the Barricades", 3, new CounterMap<>(RED, 3),
                "Each allied unit gains +2{A}/+0{H} and Blitz until end of turn.", owner);
        addIntrinsicPrintedKeyword(Keyword.Debt, 4);
        playable.addResolveEffect(() -> game.getAllFrom(controller, Base.Zone.Play,
                Predicates.isAllyUnit(controller)).forEach(unit -> {
            game.addAttackAndHealth(unit.getId(), 2, 0, true);
            game.addCombatAbility(unit.getId(), Blitz, true);
        }));
    }
}
