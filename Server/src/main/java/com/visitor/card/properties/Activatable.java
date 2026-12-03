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

    private final Card card;
    private final Game game;

    // Permanent abilities precede temporary abilities; each group keeps registration order.
    private final Map<UUID, ActivatedAbility> abilityList;
    private final Map<UUID, ActivatedAbility> turnlyAbilityList;


    // Constructors
    public Activatable(Game game, Card card) {
        this.game = game;
        this.card = card;
        abilityList = new LinkedHashMap<>();
        turnlyAbilityList = new LinkedHashMap<>();
    }

    public final boolean canActivate() {
        // The card is activatable if at least one ability is currently legal.
        for (ActivatedAbility activatedAbility : abilityList.values()) {
            if (activatedAbility.canActivate())
                return card.zone == Base.Zone.Play;
        }
        for (ActivatedAbility activatedAbility : turnlyAbilityList.values()) {
            if (activatedAbility.canActivate())
                return card.zone == Base.Zone.Play;
        }
        return false;
    }

    public boolean canActivate(UUID abilityId) {
        ActivatedAbility ability = getActivatableAbility(abilityId);
        return card.zone == Base.Zone.Play && ability != null && ability.canActivate();
    }

    public void validateTargets(UUID abilityId, Arraylist<Types.TargetSelection> targets) {
        getActivatableAbility(abilityId).validateTargets(targets);
    }

    public final Arraylist<ActivatedAbility> getActivatableAbilities() {
        Arraylist<ActivatedAbility> abilities = new Arraylist<>();
        for (ActivatedAbility activatedAbility : abilityList.values()) {
            if (activatedAbility.canActivate())
                abilities.add(activatedAbility);
        }
        for (ActivatedAbility activatedAbility : turnlyAbilityList.values()) {
            if (activatedAbility.canActivate())
                abilities.add(activatedAbility);
        }
        return abilities;
    }

    public final ActivatedAbility getActivatableAbility(UUID abilityId) {
       return abilityList.get(abilityId) != null ? abilityList.get(abilityId) : turnlyAbilityList.get(abilityId);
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

    public void endTurn() {
        turnlyAbilityList.clear();
    }

    public Arraylist<Types.TargetingAbility> getAbilityBuilders() {
        Arraylist<Types.TargetingAbility> builders = new Arraylist<>();
        abilityList.values().forEach(a -> {
            if (a.canActivate()) {
                builders.add(a.getTargetingAbility());
            }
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
        for (ActivatedAbility a : turnlyAbilityList.values()){
            a.clear();
        }
    }

    public void setAbilityTargets(UUID abilityId, Arraylist<Types.TargetSelection> targets) {
        ActivatedAbility a = abilityList.get(abilityId);
        if (a != null){
            a.setTargets(targets);
        } else {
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
        for (ActivatedAbility t : turnlyAbilityList.values()){
            targets.addAll(t.getAllTargets());
        }
        return targets;
    }

    public void newTurn() {
        turnlyAbilityList.clear();
    }
}
