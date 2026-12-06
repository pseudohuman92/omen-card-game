package com.visitor.game;

import com.visitor.card.Card;
import com.visitor.game.Event;
import com.visitor.game.parts.GameTestFixture;
import com.visitor.helpers.HelperFunctions;
import org.junit.Test;
import static org.junit.Assert.*;

public class TransformDestinationFactoriesTest {
    @Test public void simpleDestinationFactoriesReplacePrintedStatsKeywordsAndSubtypesButRetainExternalGrants() throws Exception {
        String[][] cases = {
            {"DiscardedSpecimen", "RecoveredAberration", "Reconstituted Specimen", "3", "3", "Adapt", "1", "Trample", "1"},
            {"PatientZero", "PatientOmega", "Patient Omega", "2", "3", "Adapt", "1", "Regenerate", "1"},
            {"RapidRegenerator", "ImmortalMutant", "Undying Mutant", "3", "5", "Regenerate", "3", "Trample", "1"},
            {"Assassin", "Deathbringer", "Deathbringer", "2", "2", "Deadly", "1", "Evasive", "1"}
        };
        try (GameTestFixture fixture = new GameTestFixture()) {
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            assertEquals(22, registry.missingSources().size());
            for (String[] row : cases) {
                String sourceId = "base." + row[0];
                String destinationId = "base." + row[1];
                Card live = fixture.play(HelperFunctions.createCard(fixture.game,
                        fixture.player.getId(), sourceId), fixture.player);
                assertNotNull(sourceId, live);
                live.addKeyword(Card.Keyword.Blitz, false);
                PendingTransform request = new PendingTransform(live, sourceId, destinationId);
                TransformFormDefinition definition = registry.create(request);
                definition.applyTo(live);
                assertEquals(row[2], live.name);
                assertEquals(Integer.parseInt(row[3]), live.damagable.getPrintedAttack());
                assertEquals(Integer.parseInt(row[4]), live.damagable.getPrintedHealth());
                assertEquals(Integer.parseInt(row[6]), live.getKeywordValue(Card.Keyword.valueOf(row[5])));
                assertEquals(Integer.parseInt(row[8]), live.getKeywordValue(Card.Keyword.valueOf(row[7])));
                assertTrue(live.hasKeyword(Card.Keyword.Blitz));
                assertFalse(live.getIntrinsicKeywords().contains(Card.Keyword.Blitz));
                assertEquals(destinationId, definition.destinationId());
            }
        }
    }
    @Test public void regenerativeDestinationInstallsTurnEndHandlerBoundToTheExistingLiveCard() throws Exception {
        try (GameTestFixture fixture = new GameTestFixture()) {
            Card live = fixture.play(HelperFunctions.createCard(fixture.game,
                    fixture.player.getId(), "base.RapidRegenerator"), fixture.player);
            TransformFormRegistry registry = new TransformFormRegistry();
            TransformDestinationFactories.registerImplemented(registry);
            TransformFormDefinition definition = registry.create(new PendingTransform(
                    live, "base.RapidRegenerator", "base.ImmortalMutant"));
            definition.applyTo(live);
            live.damagable.loseHealth(2);
            assertEquals(2, live.damagable.getHealth());
            live.triggeringForTransform().checkEvent(Event.turnEnd(fixture.player.getId()));
            assertEquals(4, live.damagable.getHealth());
            assertEquals(1, live.triggeringForTransform().snapshotIntrinsicEventCheckers().size());
        }
    }

}
