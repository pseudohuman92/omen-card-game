package com.visitor.game.events;

import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

/** Isolated preference lifecycle contracts; live Game mutation hooks remain to be wired. */
public class OptionalReplacementPreferencesTest {
    private final EventFoundation.Registry registry = new EventFoundation.Registry();
    private final OptionalReplacementPreferences prefs = new OptionalReplacementPreferences(registry);
    private final UUID card = UUID.randomUUID(), controller = UUID.randomUUID(), ability = UUID.randomUUID();
    private SourceSnapshot source(UUID id, UUID owner, long generation) {
        return new SourceSnapshot(id,owner,"Play",generation);
    }
    private void register() { registry.register(ability,source(card,controller,1),true); }
    @Test public void defaultsToAsk() { register(); assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,prefs.get(ability)); }
    @Test public void currentControllerCanSetAutoYes() {
        register(); prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        assertEquals(OptionalReplacementPreferences.Choice.AUTO_YES,prefs.get(ability));
    }
    @Test public void currentControllerCanChangeToAutoNo() {
        register(); prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_NO);
        assertEquals(OptionalReplacementPreferences.Choice.AUTO_NO,prefs.get(ability));
    }
    @Test public void revocationReturnsToAsk() {
        register(); prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_NO);
        prefs.set(controller,ability,OptionalReplacementPreferences.Choice.ASK_EVERY_TIME);
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,prefs.get(ability));
    }
    @Test public void foreignControllerCannotChangePreference() {
        register(); assertThrows(SecurityException.class,()->prefs.set(UUID.randomUUID(),ability,OptionalReplacementPreferences.Choice.AUTO_YES));
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,prefs.get(ability));
    }
    @Test public void inactiveAbilityCannotBeConfigured() {
        assertThrows(IllegalArgumentException.class,()->prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES));
    }
    @Test public void nonReplacementAbilityCannotBeConfigured() {
        registry.register(ability,source(card,controller,1),false);
        assertThrows(IllegalArgumentException.class,()->prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES));
    }
    @Test public void controllerRebindResetsAutomatically() {
        register(); prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        UUID newController=UUID.randomUUID();
        registry.rebindController(card,1,newController);
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,prefs.get(ability));
        prefs.set(newController,ability,OptionalReplacementPreferences.Choice.AUTO_NO);
        assertEquals(OptionalReplacementPreferences.Choice.AUTO_NO,prefs.get(ability));
    }
    @Test public void departureAndReentryReset() {
        register(); prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        registry.unregisterSource(card,1);
        registry.register(UUID.randomUUID(),source(card,controller,2),true);
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,prefs.get(ability));
    }
    @Test public void explicitTransformResetClearsSameIdentity() {
        register(); prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        assertEquals(1,prefs.resetSource(card));
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,prefs.get(ability));
    }
    @Test public void copiesDoNotInheritSettings() {
        register(); prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        UUID copiedAbility=UUID.randomUUID();
        registry.register(copiedAbility,source(UUID.randomUUID(),controller,1),true);
        assertEquals(OptionalReplacementPreferences.Choice.ASK_EVERY_TIME,prefs.get(copiedAbility));
    }
    @Test public void preferencesAreIndependentPerAbility() {
        register(); UUID second=UUID.randomUUID();
        registry.register(second,source(card,controller,1),true);
        prefs.set(controller,ability,OptionalReplacementPreferences.Choice.AUTO_YES);
        prefs.set(controller,second,OptionalReplacementPreferences.Choice.AUTO_NO);
        assertEquals(OptionalReplacementPreferences.Choice.AUTO_YES,prefs.get(ability));
        assertEquals(OptionalReplacementPreferences.Choice.AUTO_NO,prefs.get(second));
    }
}
