package com.visitor.card.dsl;

import com.visitor.card.Card;
import com.visitor.card.properties.Targetable;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Typed battlefield and zone queries returning {@link List}{@code <Card>},
 * eliminating manual {@code instanceof Card} casts across card definitions.
 */
public final class Queries {
    private Queries() {}

    public static List<Card> cardsInZone(Game game, UUID playerId, Base.Zone zone) {
        return cardsInZone(game, playerId, zone, card -> true);
    }

    public static List<Card> cardsInZone(Game game, UUID playerId, Base.Zone zone, Predicate<Card> filter) {
        List<Card> result = new ArrayList<>();
        if (game == null || zone == null || filter == null) {
            return result;
        }
        for (Targetable target : game.getAllFrom(playerId, zone, candidate -> true)) {
            if (target instanceof Card) {
                Card card = (Card) target;
                if (filter.test(card)) {
                    result.add(card);
                }
            }
        }
        return result;
    }

    public static List<Card> allyUnits(Game game, Card source) {
        return cardsInZone(game, source.controller, Base.Zone.Play,
                c -> c.hasType(Card.CardType.Unit));
    }

    public static List<Card> otherAllyUnits(Game game, Card source) {
        return cardsInZone(game, source.controller, Base.Zone.Play,
                c -> c != source && c.hasType(Card.CardType.Unit));
    }

    public static List<Card> enemyUnits(Game game, Card source) {
        return cardsInZone(game, source.controller, Base.Zone.Both_Play,
                c -> c.hasType(Card.CardType.Unit) && !source.controller.equals(c.controller));
    }

    public static List<Card> allUnitsInPlay(Game game, UUID controller) {
        return cardsInZone(game, controller, Base.Zone.Both_Play,
                c -> c.hasType(Card.CardType.Unit));
    }

    public static List<Card> allyAssets(Game game, Card source) {
        return cardsInZone(game, source.controller, Base.Zone.Play,
                c -> c.hasType(Card.CardType.Asset));
    }

    public static int readyAllyUnits(Game game, Card source) {
        return cardsInZone(game, source.controller, Base.Zone.Play,
                c -> c.hasType(Card.CardType.Unit) && !c.isDepleted()).size();
    }

    public static int otherReadyAllyUnits(Game game, Card source) {
        return cardsInZone(game, source.controller, Base.Zone.Play,
                c -> c != source && c.hasType(Card.CardType.Unit) && !c.isDepleted()).size();
    }
}
