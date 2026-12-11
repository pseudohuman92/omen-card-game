package com.visitor.sets.base;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.card.types.Cantrip;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import com.visitor.sets.MulticolorEffects;
import java.util.UUID;

import static com.visitor.protocol.Types.Knowledge.BLUE;

public final class SignalInterruption extends Cantrip {
    private static final int INSIGHT_CAP = 1;

    public SignalInterruption(Game game, UUID owner) {
        super(game, "Signal Interruption", 2, new CounterMap<>(BLUE, 2),
                "Cancel target Action or Asset unless its controller pays {2}.\n" +
                "{B}{B}{B}{B} - Cancel it unless its controller pays {4} instead.", owner);
        MulticolorEffects.installInsight(game, this, playable, INSIGHT_CAP);
        playable.addTargetSingleCard(Base.Zone.Stack,
                target -> target instanceof Card
                        && !target.getId().equals(getId())
                        && (((Card) target).hasType(CardType.Spell) || ((Card) target).hasType(CardType.Asset)),
                "Choose an Action or Asset on the stack.",
                id -> {
                    Card target = game.getCard(id);
                    if (target == null || target.zone != Base.Zone.Stack) return;
                    int tax = game.getKnowledgeCount(controller, BLUE) >= 4 ? 4 : 2;
                    boolean paid = false;
                    if (game.hasEnergy(target.controller, tax)) {
                        Arraylist<Targetable> choices = new Arraylist<>(target);
                        Arraylist<UUID> pick = game.selectFromList(
                                target.controller, choices, t -> true, 0, 1,
                                "Select " + target.name + " to pay {" + tax + "} and prevent Cancel, or confirm empty to let it be canceled.");
                        if (!game.isEnded() && !pick.isEmpty() && game.hasEnergy(target.controller, tax)) {
                            game.removeEnergy(target.controller, tax);
                            paid = true;
                        }
                    }
                    if (!game.isEnded() && !paid && target.zone == Base.Zone.Stack) {
                        game.cancel(id);
                    }
                }, false);
    }

    @Override
    public int getCost() {
        return MulticolorEffects.syncInsightCost(game, this, playable, INSIGHT_CAP);
    }

    @Override
    public int getKeywordValue(Keyword keyword) {
        if (keyword == Keyword.Insight) return INSIGHT_CAP;
        return super.getKeywordValue(keyword);
    }

    @Override
    public CounterMap<Keyword> getKeywords() {
        CounterMap<Keyword> result = super.getKeywords();
        result.put(Keyword.Insight, INSIGHT_CAP);
        return result;
    }

    @Override
    public Types.CardP.Builder toCardMessage() {
        MulticolorEffects.syncInsightCost(game, this, playable, INSIGHT_CAP);
        return super.toCardMessage();
    }
}
