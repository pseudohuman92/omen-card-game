package com.visitor.game.parts;

import com.visitor.card.properties.Damagable;
import com.visitor.card.Card;

import java.util.UUID;

public class CardDelegators extends Combat {
    /**
     * Adders
     */
    public void addAttackAndHealth(UUID cardId, int attack, int health, boolean turnly) {
        if (ended) return;
        Card c = getCard(cardId);
        if (c != null) c.addAttackAndHealth(attack, health, turnly);
    }

    public void addAttachmentTo(UUID attachedId, UUID attachmentId) {
        if (ended) return;
        Card c = getCard(attachedId);
        if (c != null && attachmentId != null && !c.attachments.contains(attachmentId)) {
            c.addAttachment(attachmentId);
        }
    }

    public void addCombatAbility(UUID cardId, Card.Keyword combatAbility, boolean turnly) {
        if (ended || combatAbility == null) return;
        Card c = getCard(cardId);
        if (c != null) c.addCombatAbility(combatAbility, turnly);
    }

    public void addShield(UUID id, int i, boolean turnly) {
        if (ended || i <= 0) return;
        Card c = getCard(id);
        if (c != null) {
            c.addShield(i, turnly);
        } else if (getPlayer(id) != null) {
            getPlayer(id).damagable.addShield(i, turnly);
        }
    }

    /**
     * Removers
     */
    public void removeAttachmentFrom(UUID attachedTo, UUID attachmentId) {
        Card c = getCard(attachedTo);
        if (c != null) c.removeAttachment(attachmentId);
    }

    public void removeAttackAndHealth(UUID cardId, int attack, int health) {
        if (ended) return;
        Card c = getCard(cardId);
        if (c != null) {
            c.loseAttack(attack);
            c.loseHealth(health);
        }
    }

    /**
     * Getters
     */
    public int getAttack(UUID cardId) {
        return getCard(cardId).getAttack();
    }

    public int getHealth(UUID cardId) {
        return getCard(cardId).getHealth();
    }

    /**
     * Setters
     */
    public void setAttackAndHealth(UUID cardId, int attack, int health) {
        if (ended) return;
        Card c = getCard(cardId);
        if (c != null) {
            c.setAttack(attack);
            c.setHealth(health);
        }
    }

    /**
     * Misc
     */
    public void heal(UUID cardId, int healAmount) {
        if (ended || healAmount <= 0) return;
        Card c = getCard(cardId);
        if (c != null) c.heal(healAmount);
    }
}
