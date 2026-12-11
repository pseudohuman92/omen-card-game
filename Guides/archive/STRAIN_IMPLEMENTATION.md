# Strain implementation decisions

The 15 Green cards use `base.ClassName` IDs in decklists and draft. The engine
has no rarity field in its card protocol. The uploaded Markdown supplied the
card data; its referenced JSON was not attached.

The interpretations below are provisional except for the main-phase Killer
action, which the user specified. They are isolated in shared mechanics and
can be revised without changing the cards' printed values.

- Damage is lethal before damage-survival triggers are checked. Adapt therefore
  cannot save a unit from lethal damage. A permanent health bonus increases both
  current and maximum health, matching the existing engine's stat modifier.
  A new battlefield entry resets stats to printed values; death events still
  observe the departing instance's final values.
- Once-per-turn limits reset at the start of **each** player's turn. Events in
  one batch follow the existing FIFO event order. Harvest requires the source to
  remain in play when a death event is processed; a source dying in that batch
  does not trigger. Graft is put on the stack and chooses a surviving recipient
  when it resolves. If there is no recipient, it does nothing.
- Tissue Transplant sacrifices as an additional cost, so its death triggers
  occur even if the spell is countered. The recipient must be a different unit.
  If it leaves play before resolution, the buff does nothing. Its donated stats
  are captured from the sacrificed card's original printed values.
- As requested, Killer is a main-phase activated attack on an enemy unit. It
  depletes the attacker, works immediately after entry, exchanges combat
  damage, and removes its keyword when used. The keyword returns on a new
  battlefield entry. Combat damage attribution
  is recorded at death for Bonebreaker and Alpha Predator. A dead killer gets
  no payoff. First Strike and Deadly participate in the damage exchange.
- Death history includes units and tokens, keyed by controller at death. It
  resets as each new turn begins. The Prime Organism counts prior friendly
  deaths in that turn, capped at three.
- Regenerate heals at the end of its controller's turn. The client keyword
  tooltip reflects this timing. Spell damage and printed card text retain their
  existing client rendering path; cards without art use the existing placeholder.
