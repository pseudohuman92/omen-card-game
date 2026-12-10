package com.visitor.card.properties;

import com.visitor.card.Card;
import com.visitor.game.Player;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.helpers.CounterMap;
import com.visitor.protocol.Types;
import org.apache.commons.lang3.function.TriConsumer;

import java.util.function.Supplier;

/**
 * Owns study eligibility and results for a card in hand. A normal study grants
 * energy capacity and knowledge once per game; Research spends one keyword point
 * instead and may be repeated while points remain.
 */
public class Studiable {

    private final Card card;
    private final Game game;

    private final boolean purging;
    private boolean studied;
    private boolean studiedThisGame;
    private boolean researchedThisTurn;

    private final Arraylist<Supplier<Boolean>> studyConditions;
    private final Arraylist<TriConsumer<Player, Boolean, CounterMap<Types.Knowledge>>> studyEffects;


    public Studiable(Game game, Card card, TriConsumer<Player, Boolean, CounterMap<Types.Knowledge>> additionalStudy, boolean purging) {
        this.card = card;
        this.game = game;
        this.purging = purging;
        this.studied = false;
        this.studiedThisGame = false;
        this.researchedThisTurn = false;
        studyEffects = new Arraylist<>(additionalStudy);
        studyConditions = new Arraylist<>(() -> this.game.canStudy(this.card.controller) && this.card.zone == Base.Zone.Hand);

        studyEffects.add((player, regular, knowledge) -> {
            if (this.purging) {
                this.card.zone = null;
                game.extractCard(card.getId());
            }
            studied = true;
            studiedThisGame = true;
            if (card.getKeywordValue(Card.Keyword.Research) > 0) {
                // Research keeps the card in hand and grants no energy or knowledge.
                researchedThisTurn = true;
                card.removeKeyword(Card.Keyword.Research, 1);
            } else {
                player.addEnergy(1, false);
                player.addMaxEnergy(1);
                player.addKnowledge(knowledge, true);
            }
            if (regular) {
                player.removeStudy(1);
            }
        });
    }

    public Studiable(Game game, Card card, TriConsumer<Player, Boolean, CounterMap<Types.Knowledge>> additionalStudy) {
        this(game, card, additionalStudy, false);
    }

    public Studiable(Game game, Card card) {
        this(game, card, (a, b, c) -> {});
    }

    public final boolean canStudy() {
        // The normal once-per-game limit does not prevent repeated Research studies.
        boolean hasResearch = card.getKeywordValue(Card.Keyword.Research) > 0;
        boolean b = hasResearch || !studiedThisGame;
        for (Supplier<Boolean> s : studyConditions)
            b = b && s.get();
        return b;
    }

    /**
     * Apply all registered study effects in order. The default effect grants resources
     * only when Research is exhausted; regular studies consume an available study.
     */
    public final void study(Player player, boolean regular, CounterMap<Types.Knowledge> knowledge) {
        studied = true;
        for (TriConsumer<Player, Boolean, CounterMap<Types.Knowledge>>  s : studyEffects)
            s.accept(player, regular, knowledge);
    }

    public final void clear(){
        // A zone reset does not erase the once-per-game normal-study history.
        studied = false;
        researchedThisTurn = false;
    }

    public final void copyRuntimeStateFrom(Studiable source) {
        if (source == null) return;
        this.studied = source.studied;
        this.studiedThisGame = source.studiedThisGame;
        this.researchedThisTurn = source.researchedThisTurn;
    }


    public Studiable addStudyEffect(TriConsumer<Player, Boolean, CounterMap<Types.Knowledge>> additionalStudyEffect) {
        studyEffects.add(additionalStudyEffect);
        return this;
    }

    public boolean isStudied() {
        return studied;
    }

    public boolean wasResearchedThisTurn() {
        return researchedThisTurn;
    }

    public void endTurn() {
        studied = false;
        researchedThisTurn = false;
    }
}
