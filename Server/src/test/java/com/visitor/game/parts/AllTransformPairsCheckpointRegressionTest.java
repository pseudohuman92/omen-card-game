package com.visitor.game.parts;

import com.visitor.card.Card;
import com.visitor.game.PendingTransform;
import com.visitor.game.TransformCatalog;
import com.visitor.helpers.HelperFunctions;
import java.util.Map;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercise every approved source-owned Transform pair at the safe checkpoint. */
public class AllTransformPairsCheckpointRegressionTest {
    private static final class DeterministicGame extends Game {
        @Override public com.visitor.helpers.Arraylist<UUID> selectFromZone(UUID player, Base.Zone zone,
                java.util.function.Predicate<com.visitor.card.properties.Targetable> valid, int min, int max, String message) {
            com.visitor.helpers.Arraylist<UUID> result = new com.visitor.helpers.Arraylist<>();
            for (com.visitor.card.properties.Targetable target : getAllFrom(player, zone, valid)) {
                if (result.size() >= max) break;
                result.add(target.getId());
            }
            if (result.size() < min) throw new AssertionError("Insufficient valid targets: " + message);
            return result;
        }
    }

    @Test public void allTwentySixPairsPreserveIdentityControllerZoneAndProgress() throws Exception {
        try (GameTestFixture f = new GameTestFixture(new DeterministicGame())) {
            assertEquals(26, TransformCatalog.links().size());
            for (Map.Entry<String, String> pair : TransformCatalog.links().entrySet()) {
                Card source = HelperFunctions.createCard(f.game, f.player.getId(), pair.getKey());
                assertNotNull(pair.getKey(), source);
                f.play(source, f.player);
                UUID id = source.getId();
                UUID controller = source.controller;
                assertTrue(pair.getKey(), f.game.enqueuePendingTransform(
                        new PendingTransform(source, pair.getKey(), pair.getValue())));
                f.game.changePhase();
                Card evolved = f.game.getCard(id);
                assertNotNull(pair.getKey(), evolved);
                assertNotSame(pair.getKey(), source, evolved);
                assertEquals(pair.getKey(), id, evolved.getId());
                assertEquals(pair.getKey(), controller, evolved.controller);
                assertEquals(pair.getKey(), Base.Zone.Play, evolved.zone);
                assertSame(pair.getKey(), source.getTransformProgress(), evolved.getTransformProgress());
                assertTrue(pair.getKey(), evolved.getTransformProgress().isTransformed());
                assertEquals(pair.getKey(), pair.getValue(),
                        evolved.getTransformProgress().transformedDestination());
                assertTrue(pair.getKey(), com.visitor.game.Deck.isGeneratedOnly(pair.getValue()));
                Card copy = evolved.freshCopy(controller);
                assertNotNull(pair.getKey(), copy);
                assertNotSame(pair.getKey(), evolved, copy);
                assertNotEquals(pair.getKey(), evolved.getId(), copy.getId());
                assertTrue(pair.getKey(), copy.getTransformProgress().isTransformed());
                assertEquals(pair.getKey(), pair.getValue(),
                        copy.getTransformProgress().transformedDestination());
                com.visitor.protocol.Types.CardP evolvedSnapshot = evolved.toCardMessage().build();
                assertEquals(pair.getKey(), id.toString(), evolvedSnapshot.getId());
                assertEquals(pair.getKey(), controller.toString(), evolvedSnapshot.getController());
                assertEquals(pair.getKey(), Base.Zone.Play.toString(), evolvedSnapshot.getZone());
                assertTrue(pair.getKey(), evolvedSnapshot.hasTransforming());
                assertTrue(pair.getKey(), evolvedSnapshot.getTransforming().getTransformed());
                assertEquals(pair.getKey(), pair.getKey(), evolvedSnapshot.getTransforming().getSourceFormId());
                assertEquals(pair.getKey(), pair.getValue(), evolvedSnapshot.getTransforming().getDestinationFormId());
                com.visitor.protocol.Types.CardP copySnapshot = copy.toCardMessage().build();
                assertEquals(pair.getKey(), copy.getId().toString(), copySnapshot.getId());
                assertTrue(pair.getKey(), copySnapshot.getTransforming().getTransformed());
                assertEquals(pair.getKey(), pair.getValue(), copySnapshot.getTransforming().getDestinationFormId());
            }
        }
    }
}
