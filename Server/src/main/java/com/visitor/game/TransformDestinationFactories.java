package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.card.containers.EventChecker;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.game.Event;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.CounterMap;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Explicit destination-bound factories. Each factory creates a detached
 * prototype from the live source class, then replaces its printed metadata.
 */
public final class TransformDestinationFactories {
    private static final Set<String> IMPLEMENTED;
    static {
        Set<String> sources = new LinkedHashSet<>();
        sources.add("base.DiscardedSpecimen");
        sources.add("base.PatientZero");
        sources.add("base.RapidRegenerator");
        sources.add("base.Assassin");
        sources.add("base.BlitzRobbers");
        sources.add("base.HitTeam");
        sources.add("base.Necropainter");
        sources.add("base.NeuralAnalyst");
        sources.add("base.RecklessMercenary");
        sources.add("base.AlphaPredator");
        sources.add("base.TacticalGenius");
        sources.add("base.ThePrimeOrganism");
        sources.add("base.ExperimentalDrone");
        sources.add("base.QuantumTechnician");
        sources.add("base.ShieldTechnician");
        sources.add("base.SoulArchivist");
        IMPLEMENTED = Collections.unmodifiableSet(sources);
    }

    private TransformDestinationFactories() {}

    public static Set<String> implementedSources() { return IMPLEMENTED; }

    /** Register the destination-specific factories completed in this batch. */
    public static void registerImplemented(TransformFormRegistry registry) {
        if (registry == null) throw new IllegalArgumentException("Missing Transform registry");
        registry.register("base.DiscardedSpecimen", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.RecoveredAberration", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.PatientZero", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.PatientOmega", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.RapidRegenerator", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.ImmortalMutant", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });
        registry.register("base.Assassin", live -> {
            Card destination = live.createTransformDestination();
            return new TransformFormDefinition("base.Deathbringer", destination,
                    destination.activatableForTransform().snapshotIntrinsicAbilities(),
                    destination.triggeringForTransform().snapshotIntrinsicEventCheckers());
        });

        registry.register("base.BlitzRobbers", live -> {
            Game game = live.gameForTransform();
            EventChecker damage = EventChecker.dealCombatDamageChecker(game, live,
                    (source, target, dealt) -> target.equals(game.getOpponentId(live.controller)) && dealt.amount > 0,
                    (source, target, dealt) -> game.draw(live.controller, 1));
            return form(live, "base.NotoriousRaiders", "Notorious Raiders",
                    "Whenever this unit deals attack damage to a player, draw a card.",
                    2, 2, 0, new String[]{"Human", "Robber"}, keywords(Card.Keyword.Blitz, 1),
                    Collections.singletonList(damage));
        });
        registry.register("base.HitTeam", live -> {
            Game game = live.gameForTransform();
            EventChecker attack = EventChecker.attackChecker(game, live,
                    attackers -> attackers.stream().anyMatch(attacker -> attacker.getId().equals(live.getId())),
                    attackers -> game.loseHealth(game.getOpponentId(live.controller), 2));
            return form(live, "base.VeteranHitTeam", "Veteran Hit Team",
                    "Whenever this unit attacks, deal 2 damage to your opponent.",
                    3, 3, 0, new String[]{"Human", "Operative"}, keywords(Card.Keyword.FirstStrike, 1),
                    Collections.singletonList(attack));
        });
        registry.register("base.Necropainter", live -> {
            Game game = live.gameForTransform();
            EventChecker death = EventChecker.deathChecker(game, live, dead -> {
                if (dead.hasType(Card.CardType.Unit)) {
                    game.loseHealth(game.getOpponentId(live.controller), 1);
                    game.gainHealth(live.controller, 1);
                }
            });
            EventChecker sacrifice = EventChecker.of(game, live, Event.EventType.Sacrifice,
                    event -> event.data.get(0) instanceof Card
                            && ((Card) event.data.get(0)).controller.equals(live.controller),
                    event -> game.forecast(live.controller, 1));
            return form(live, "base.SoulPainter", "Soul Sculptor",
                    "Whenever a unit dies, your opponent loses 1{H} and you gain 1{H}.\\nWhenever you sacrifice an allied unit, Forecast 1.",
                    2, 3, 0, new String[]{"Human", "Necromancer"}, keywords(),
                    java.util.Arrays.asList(death, sacrifice));
        });
        registry.register("base.RecklessMercenary", live -> form(live, "base.InfamousMercenary",
                "Infamous Mercenary", "", 5, 4, 0,
                new String[]{"Human", "Mercenary"},
                keywords(Card.Keyword.Blitz, 1, Card.Keyword.FirstStrike, 1)));
        registry.register("base.AlphaPredator", live -> {
            Game game = live.gameForTransform();
            EventChecker kill = EventChecker.of(game, live, Event.EventType.Death,
                    event -> event.getCombatKillerId() != null && event.getCombatKillerId().equals(live.getId())
                            && event.data.get(0) instanceof Card
                            && !((Card) event.data.get(0)).getId().equals(live.getId()),
                    event -> game.heal(live.getId(), live.damagable.getMaxHealth()));
            return form(live, "base.ApexPredator", "Apex Predator",
                    "Whenever this unit kills another unit in combat, heal all damage from it.",
                    6, 6, 0, new String[]{"Beast", "Predator"},
                    keywords(Card.Keyword.Killer, 1, Card.Keyword.Trample, 1, Card.Keyword.Regenerate, 2),
                    Collections.singletonList(kill));
        });
        registry.register("base.TacticalGenius", live -> {
            Game game = live.gameForTransform();
            EventChecker attack = EventChecker.attackChecker(game, live,
                    attackers -> attackers.size() >= 3,
                    attackers -> attackers.stream().filter(c -> c.controller.equals(live.controller)
                            && c.zone == Base.Zone.Play).forEach(c -> c.addAttackAndHealth(1, 0, true)));
            return form(live, "base.WarStrategist", "War Strategist",
                    "When this unit enters play, each allied unit gains +1{A}/+0{H} and Blitz until end of turn.\nWhenever you declare an attack with at least three allied units, each attacking allied unit gains +1{A}/+0{H} until end of turn.",
                    2, 3, 0, new String[]{"Human", "Strategist"}, keywords(),
                    Collections.singletonList(attack));
        });
        registry.register("base.ThePrimeOrganism", live -> {
            Game game = live.gameForTransform();
            EventChecker death = EventChecker.deathChecker(game, live, dead -> {
                if (dead.hasType(Card.CardType.Unit) && !dead.getId().equals(live.getId())
                        && dead.controller.equals(live.controller) && live.zone == Base.Zone.Play)
                    live.addAttackAndHealth(1, 1, false);
            });
            return form(live, "base.ThePerfectOrganism", "The Perfect Organism",
                    "Whenever another allied unit dies, give this unit +1{A}/+1{H}.",
                    7, 7, 0, new String[]{"Aberration", "Chimera"},
                    keywords(Card.Keyword.Trample, 1, Card.Keyword.Regenerate, 2),
                    Collections.singletonList(death));
        });
        registry.register("base.ExperimentalDrone", live -> {
            Game game = live.gameForTransform();
            EventChecker forecast = EventChecker.startOfTurnChecker(game, live, true,
                    () -> game.forecast(live.controller, 1));
            return form(live, "base.PredictiveDrone", "Predictive Drone",
                    "At the start of your turn, Forecast 1.", 2, 3, 0,
                    new String[]{"Machine", "Researcher"},
                    keywords(Card.Keyword.Evasive, 1, Card.Keyword.Forecast, 2),
                    Collections.emptyList(), Collections.singletonList(forecast));
        });
        registry.register("base.QuantumTechnician", live -> {
            Game game = live.gameForTransform();
            ActivatedAbility ability = new ActivatedAbility(game, live, 0,
                    "{Use}: Gain {2} this turn. Forecast 1.",
                    () -> { game.addEnergy(live.controller, 2, true); game.forecast(live.controller, 1); })
                    .setDepleting().setSlow();
            return form(live, "base.QuantumEngineer", "Quantum Engineer",
                    "{Use}: Gain {2} this turn. Forecast 1.", 3, 5, 0,
                    new String[]{"Human", "Technician"}, keywords(),
                    Collections.singletonList(ability), Collections.emptyList());
        });
        registry.register("base.ShieldTechnician", live -> {
            Game game = live.gameForTransform();
            EventChecker entry = EventChecker.of(game, live, Event.EventType.Enter_Play,
                    event -> event.data.get(0) instanceof Card
                            && ((Card) event.data.get(0)).getId().equals(live.getId()),
                    event -> {
                        if (game.getAllFrom(live.controller, Base.Zone.Play,
                                target -> com.visitor.helpers.Predicates.isAllyUnit(live.controller).test(target)
                                        && !target.getId().equals(live.getId())).isEmpty()) return;
                        java.util.UUID target = game.selectFromZone(live.controller, Base.Zone.Play,
                                candidate -> com.visitor.helpers.Predicates.isAllyUnit(live.controller).test(candidate)
                                        && !candidate.getId().equals(live.getId()),
                                1, 1, "Choose another allied unit to gain Shield 1.").get(0);
                        game.addShield(target, 1, false);
                    });
            ActivatedAbility ability = new ActivatedAbility(game, live, 1,
                    "{1}, {Use}: Give another allied unit 1{S}.")
                    .addTargeting(Base.Zone.Both_Play,
                            target -> com.visitor.helpers.Predicates.isAllyUnit(live.controller).test(target)
                                    && !target.getId().equals(live.getId()),
                            1, 1, "Choose another allied unit.", id -> game.addShield(id, 1, false), false)
                    .setDepleting().setSlow();
            return form(live, "base.BarrierEngineer", "Barrier Engineer",
                    "When this unit enters play, give another allied unit 1{S}.\\n{1}, {Use}: Give another allied unit 1{S}.",
                    3, 4, 2, new String[]{"Human", "Engineer"}, keywords(),
                    Collections.singletonList(ability), Collections.singletonList(entry));
        });
        registry.register("base.SoulArchivist", live -> {
            Game game = live.gameForTransform();
            java.util.concurrent.atomic.AtomicBoolean used = new java.util.concurrent.atomic.AtomicBoolean(false);
            EventChecker reset = EventChecker.startOfTurnChecker(game, live, () -> used.set(false));
            EventChecker death = EventChecker.deathChecker(game, live, dead -> {
                if (live.zone != Base.Zone.Play || used.get() || !dead.hasType(Card.CardType.Unit)
                        || !dead.controller.equals(live.controller) || dead.getId().equals(live.getId())) return;
                used.set(true);
                game.forecast(live.controller, 1);
                java.util.function.Predicate<com.visitor.card.properties.Targetable> eligible = target ->
                        target instanceof Card && ((Card) target).hasType(Card.CardType.Unit)
                                && ((Card) target).getPrintedCost() <= 3;
                if (game.getAllFrom(live.controller, Base.Zone.Discard_Pile, eligible).isEmpty()) return;
                java.util.UUID chosen = game.selectFromZone(live.controller, Base.Zone.Discard_Pile,
                        eligible, 0, 1, "You may return a unit costing 3 or less to your hand.")
                        .getOrDefault(0, null);
                if (chosen != null) game.getCard(chosen).moveToZone(Base.Zone.Hand);
            });
            return form(live, "base.KeeperoftheDead", "Keeper of the Dead",
                    "The first time each turn another allied unit dies, Forecast 1. You may return a unit card with cost {3} or less from your discard pile to your hand.",
                    3, 5, 0, new String[]{"Human", "Necromancer"},
                    keywords(Card.Keyword.Deadly, 1), java.util.Arrays.asList(reset, death));
        });
        registry.register("base.NeuralAnalyst", live -> {
            Game game = live.gameForTransform();
            java.util.concurrent.atomic.AtomicBoolean blueDrawn = new java.util.concurrent.atomic.AtomicBoolean(false);
            EventChecker reset = EventChecker.startOfTurnChecker(game, live, () -> blueDrawn.set(false));
            EventChecker blue = EventChecker.of(game, live, Event.EventType.Knowledge_Gained,
                    event -> event.data.get(0).equals(live.controller)
                            && event.getGainedKnowledge(com.visitor.protocol.Types.Knowledge.BLUE) > 0,
                    event -> { if (!blueDrawn.getAndSet(true)) game.draw(live.controller, 1); });
            EventChecker growth = EventChecker.of(game, live, Event.EventType.Knowledge_Gained,
                    event -> event.data.get(0).equals(live.controller),
                    event -> live.addAttackAndHealth(2, 2, true));
            return form(live, "base.NeuralAscendant", "Neural Ascendant",
                    "The first time each turn you gain {B}, draw a card.\\nWhenever you gain knowledge, give this unit +2{A}/+2{H} until end of turn.",
                    3, 5, 0, new String[]{"Human", "Analyst"}, keywords(),
                    java.util.Arrays.asList(reset, blue, growth));
        });
    }

    private static CounterMap<Card.Keyword> keywords(Object... values) {
        CounterMap<Card.Keyword> result = new CounterMap<>();
        for (int i = 0; i < values.length; i += 2)
            result.put((Card.Keyword) values[i], (Integer) values[i + 1]);
        return result;
    }

    private static TransformFormDefinition form(Card live, String destinationId, String name, String text,
            int attack, int health, int shield, String[] subtypes, CounterMap<Card.Keyword> keywords) {
        return form(live, destinationId, name, text, attack, health, shield, subtypes, keywords, Collections.emptyList());
    }

    private static TransformFormDefinition form(Card live, String destinationId, String name, String text,
            int attack, int health, int shield, String[] subtypes, CounterMap<Card.Keyword> keywords,
            java.util.List<EventChecker> additionalHandlers) {
        return form(live, destinationId, name, text, attack, health, shield, subtypes, keywords,
                Collections.emptyList(), additionalHandlers);
    }

    private static TransformFormDefinition form(Card live, String destinationId, String name, String text,
            int attack, int health, int shield, String[] subtypes, CounterMap<Card.Keyword> keywords,
            java.util.List<ActivatedAbility> additionalAbilities, java.util.List<EventChecker> additionalHandlers) {
        if (live == null || live.damagable == null)
            throw new IllegalArgumentException("Destination factory requires a live Unit source");
        Card prototype = live;
        prototype.name = name;
        prototype.text = text;
        prototype.subtypes.clear();
        for (String subtype : subtypes)
            prototype.subtypes.add(Card.CardSubtype.valueOf(subtype));
        prototype.replacePrototypePrintedKeywords(keywords);
        prototype.damagable.applyTransformedPrintedStats(attack, health, shield);
        java.util.List<EventChecker> handlers = new java.util.ArrayList<>(additionalHandlers);
        if (keywords.getOrDefault(Card.Keyword.Regenerate, 0) > 0) {
            Game game = live.gameForTransform();
            handlers.add(EventChecker.of(game, live, Event.EventType.Turn_End,
                    event -> live.zone == Base.Zone.Play && event.playersTurnEnd(live.controller)
                            && live.getKeywordValue(Card.Keyword.Regenerate) > 0,
                    event -> game.heal(live.getId(), live.getKeywordValue(Card.Keyword.Regenerate))));
        }
        return new TransformFormDefinition(destinationId, prototype,
                additionalAbilities, handlers);
    }
}
