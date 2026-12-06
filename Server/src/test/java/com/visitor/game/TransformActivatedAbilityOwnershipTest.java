package com.visitor.game;

import com.visitor.card.containers.ActivatedAbility;
import com.visitor.card.properties.Activatable;
import com.visitor.game.parts.Game;
import com.visitor.sets.base.Stormtrooper;
import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import static org.junit.Assert.*;

public class TransformActivatedAbilityOwnershipTest {
    @Test public void intrinsicReplacementRetainsExternalAndTurnOnlyAbilityIds() {
        Game game = new Game();
        Stormtrooper card = new Stormtrooper(game, UUID.randomUUID());
        Activatable activatable = new Activatable(game, card);
        ActivatedAbility source = new ActivatedAbility(game, card, 0, "Source");
        ActivatedAbility evolved = new ActivatedAbility(game, card, 0, "Evolved");
        ActivatedAbility external = new ActivatedAbility(game, card, 0, "External");
        ActivatedAbility temporary = new ActivatedAbility(game, card, 0, "Temporary");
        activatable.addActivatedAbility(source);
        activatable.addExternallyGrantedAbility(external);
        activatable.addActivatedAbility(temporary, true);
        activatable.replaceIntrinsicAbilities(Arrays.asList(evolved));
        assertNull(activatable.getActivatableAbility(source.id));
        assertSame(evolved, activatable.getActivatableAbility(evolved.id));
        assertSame(external, activatable.getActivatableAbility(external.id));
        assertSame(temporary, activatable.getActivatableAbility(temporary.id));
        assertThrows(IllegalArgumentException.class,
                () -> activatable.replaceIntrinsicAbilities(Collections.singletonList(null)));
        assertSame(evolved, activatable.getActivatableAbility(evolved.id));
        activatable.endTurn();
        assertNull(activatable.getActivatableAbility(temporary.id));
        assertSame(external, activatable.getActivatableAbility(external.id));
    }
}
