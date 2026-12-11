/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.visitor.card.properties;

import com.visitor.card.Card;
import com.visitor.game.parts.Base;
import com.visitor.game.parts.Game;
import com.visitor.helpers.Arraylist;
import com.visitor.card.containers.ActivatedAbility;
import com.visitor.protocol.Types;

import java.util.UUID;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Activated abilities attached to a card in play. Permanent and turn-only
 * abilities are kept separately, with registration order preserved within each
 * group; the ability UUID selects the exact action and its target requirements.
 */
public class Activatable {

    private Card card;
    private final Game game;

    // Permanent abilities precede temporary abilities; each group keeps registration order.
    private final Map<UUID, ActivatedAbility> abilityList;
    private final Map<UUID, ActivatedAbility> externallyGrantedAbilityList;
    private final Map<UUID, ActivatedAbility> turnlyAbilityList;


    // Constructors
    public Activatable(Game game, Card card) {
        this.game = game;
        this.card = card;
        abilityList = new LinkedHashMap<>();
        externallyGrantedAbilityList = new LinkedHashMap<>();
        turnlyAbilityList = new LinkedHashMap<>();
    }

    public final boolean canActivate() {
        if (card.isLockedDown()) return false;
        // The card is activatable if at least one ability is currently legal.
        for (ActivatedAbility activatedAbility : abilityList.values()) {
            if (activatedAbility.canActivate())
                return card.zone == Base.Zone.Play;
        }
        for (ActivatedAbility activatedAbility : externallyGrantedAbilityList.values()) {
            if (activatedAbility.canActivate()) return card.zone == Base.Zone.Play;
        }
        for (ActivatedAbility activatedAbility : turnlyAbilityList.values()) {
            if (activatedAbility.canActivate())
                return card.zone == Base.Zone.Play;
        }
        return false;
    }

    public boolean canActivate(UUID abilityId) {
        if (card.isLockedDown()) return false;
        ActivatedAbility ability = getActivatableAbility(abilityId);
        return card.zone == Base.Zone.Play && ability != null && ability.canActivate();
    }

    public void validateTargets(UUID abilityId, Arraylist<Types.TargetSelection> targets) {
        getActivatableAbility(abilityId).validateTargets(targets);
    }

    public final Arraylist<ActivatedAbility> getActivatableAbilities() {
        Arraylist<ActivatedAbility> abilities = new Arraylist<>();
        if (card.isLockedDown()) return abilities;
        for (ActivatedAbility activatedAbility : abilityList.values()) {
            if (activatedAbility.canActivate())
                abilities.add(activatedAbility);
        }
        for (ActivatedAbility activatedAbility : externallyGrantedAbilityList.values()) {
            if (activatedAbility.canActivate()) abilities.add(activatedAbility);
        }
        for (ActivatedAbility activatedAbility : turnlyAbilityList.values()) {
            if (activatedAbility.canActivate())
                abilities.add(activatedAbility);
        }
        return abilities;
    }

    public final ActivatedAbility getActivatableAbility(UUID abilityId) {
       return abilityList.containsKey(abilityId) ? abilityList.get(abilityId)
               : externallyGrantedAbilityList.containsKey(abilityId) ? externallyGrantedAbilityList.get(abilityId)
               : turnlyAbilityList.get(abilityId);
    }


    public final void activate(UUID abilityId) {
        getActivatableAbility(abilityId).activate();
    }

    // Adders
    public Activatable addActivatedAbility(ActivatedAbility ability, boolean turnly) {
        if (turnly)
            turnlyAbilityList.put(ability.id, ability);
        else
            abilityList.put(ability.id, ability);
        return this;
    }

    public Activatable addActivatedAbility(ActivatedAbility ability) {
        return addActivatedAbility(ability, false);
    }

    /** External permanent grants persist when a Transform replaces printed abilities. */
    public Activatable addExternallyGrantedAbility(ActivatedAbility ability) {
        if (ability == null) throw new IllegalArgumentException("Missing external ability");
        externallyGrantedAbilityList.put(ability.id, ability);
        return this;
    }

    public java.util.List<ActivatedAbility> snapshotIntrinsicAbilities() {
        return new java.util.ArrayList<>(abilityList.values());
    }

    /** Restore the exact intrinsic ability references after an aborted Transform. */
    public void restoreIntrinsicAbilities(java.util.Collection<ActivatedAbility> snapshot) {
        if (snapshot == null || snapshot.contains(null)) throw new IllegalArgumentException("Invalid ability snapshot");
        abilityList.clear();
        for (ActivatedAbility ability : snapshot) abilityList.put(ability.id, ability);
    }

    /** Replace only printed intrinsic abilities, preserving external and turn-only grants. */
    public void replaceIntrinsicAbilities(java.util.Collection<ActivatedAbility> replacements) {
        if (replacements == null || replacements.contains(null))
            throw new IllegalArgumentException("Invalid intrinsic ability replacement");
        Map<UUID, ActivatedAbility> next = new LinkedHashMap<>();
        for (ActivatedAbility ability : replacements) next.put(ability.id, ability);
        abilityList.clear();
        abilityList.putAll(next);
    }

    /** Carry independent grants onto the replacement form and rebind their owning card. */
    public void copyExternalRuntimeStateFrom(Activatable source) {
        if (source == null) throw new IllegalArgumentException("Missing source activatable state");
        source.externallyGrantedAbilityList.forEach((id, ability) -> {
            ability.rebindCard(card);
            externallyGrantedAbilityList.put(id, ability);
        });
        source.turnlyAbilityList.forEach((id, ability) -> {
            ability.rebindCard(card);
            turnlyAbilityList.put(id, ability);
        });
    }

    public void endTurn() {
        turnlyAbilityList.clear();
    }

    public Arraylist<Types.TargetingAbility> getAbilityBuilders() {
        Arraylist<Types.TargetingAbility> builders = new Arraylist<>();
        if (card.isLockedDown()) return builders;
        abilityList.values().forEach(a -> {
            if (a.canActivate()) {
                builders.add(a.getTargetingAbility());
            }
        });
        externallyGrantedAbilityList.values().forEach(a -> {
            if (a.canActivate()) builders.add(a.getTargetingAbility());
        });
        turnlyAbilityList.values().forEach(a -> {
            if (a.canActivate()) {
                builders.add(a.getTargetingAbility());
            }
        });
        return builders;
    }

    public void clear() {
        for (ActivatedAbility a : abilityList.values()){
            a.clear();
        }
        for (ActivatedAbility a : externallyGrantedAbilityList.values()) a.clear();
        for (ActivatedAbility a : turnlyAbilityList.values()){
            a.clear();
        }
    }

    public void setAbilityTargets(UUID abilityId, Arraylist<Types.TargetSelection> targets) {
        ActivatedAbility a = abilityList.get(abilityId);
        if (a != null){
            a.setTargets(targets);
        } else {
            a = externallyGrantedAbilityList.get(abilityId);
            if (a != null) { a.setTargets(targets); return; }
            a = turnlyAbilityList.get(abilityId);
            if (a != null){
                a.setTargets(targets);
            }
        }
    }

    public Arraylist<UUID> getAllTargets() {
        Arraylist<UUID> targets = new Arraylist<>();
        for (ActivatedAbility t : abilityList.values()){
            targets.addAll(t.getAllTargets());
        }
        for (ActivatedAbility t : externallyGrantedAbilityList.values()) targets.addAll(t.getAllTargets());
        for (ActivatedAbility t : turnlyAbilityList.values()){
            targets.addAll(t.getAllTargets());
        }
        return targets;
    }

    public void newTurn() {
        turnlyAbilityList.clear();
    }
}
