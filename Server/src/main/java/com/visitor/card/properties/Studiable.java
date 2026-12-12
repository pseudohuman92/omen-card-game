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
 * energy capacity and knowledge once per game.
 */
public class Studiable {

    private final Card card;
    private final Game game;

    private final boolean purging;
    private boolean studied;
    private boolean studiedThisGame;

    private final Arraylist<Supplier<Boolean>> studyConditions;
    private final Arraylist<TriConsumer<Player, Boolean, CounterMap<Types.Knowledge>>> studyEffects;


    public Studiable(Game game, Card card, TriConsumer<Player, Boolean, CounterMap<Types.Knowledge>> additionalStudy, boolean purging) {
        this.card = card;
        this.game = game;
        this.purging = purging;
        this.studied = false;
        this.studiedThisGame = false;
        studyEffects = new Arraylist<>(additionalStudy);
        studyConditions = new Arraylist<>(() -> this.game.canStudy(this.card.controller) && this.card.zone == Base.Zone.Hand);

        studyEffects.add((player, regular, knowledge) -> {
            if (this.purging) {
                game.extractCard(card.getId());
                this.card.zone = Base.Zone.None;
            }
            studied = true;
            studiedThisGame = true;
            player.addEnergy(1, false);
            player.addMaxEnergy(1);
            player.addKnowledge(knowledge, true);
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
        boolean b = !studiedThisGame && !card.isImpulseCard();
        for (Supplier<Boolean> s : studyConditions)
            b = b && s.get();
        return b;
    }

    /**
     * Apply all registered study effects in order. Regular studies consume an available study.
     */
    public final void study(Player player, boolean regular, CounterMap<Types.Knowledge> knowledge) {
        studied = true;
        for (TriConsumer<Player, Boolean, CounterMap<Types.Knowledge>>  s : studyEffects)
            s.accept(player, regular, knowledge);
    }

    public final void clear(){
        // A zone reset does not erase the once-per-game normal-study history.
        studied = false;
    }


    public Studiable addStudyEffect(TriConsumer<Player, Boolean, CounterMap<Types.Knowledge>> additionalStudyEffect) {
        studyEffects.add(additionalStudyEffect);
        return this;
    }

    public boolean isStudied() {
        return studied;
    }

    public boolean isStudiedThisGame() {
        return studiedThisGame;
    }

    public void endTurn() {
        studied = false;
    }
}
