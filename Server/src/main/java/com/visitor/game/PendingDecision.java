package com.visitor.game;

import com.visitor.protocol.ClientGameMessages.ClientGameMessage;
import com.visitor.protocol.ServerGameMessages.ServerGameMessage;
import com.visitor.protocol.Types;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * One outstanding prompt and the exact reply it permits. A response is accepted only from the
 * chosen player, for this prompt type, and within the offered targets or numeric range. Keeping
 * the request here also prevents an early packet from satisfying a later, unrelated prompt.
 */
public final class PendingDecision {
    private final UUID playerId;
    private final String decisionId;
    private final ServerGameMessage request;
    public final CompletableFuture<Object> answer = new CompletableFuture<>();

    public PendingDecision(UUID playerId, ServerGameMessage request) {
        this.playerId = java.util.Objects.requireNonNull(playerId, "playerId");
        this.request = java.util.Objects.requireNonNull(request, "request");
        this.decisionId = extractDecisionId(request);
        if (!isValidUuid(this.decisionId)) {
            throw new IllegalArgumentException("PendingDecision requires a valid UUID decisionId");
        }
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getDecisionId() {
        return decisionId;
    }

    public ServerGameMessage getRequest() {
        return request;
    }

    private static String extractDecisionId(ServerGameMessage request) {
        switch (request.getPayloadCase()) {
            case SELECTFROM:
                return request.getSelectFrom().getDecisionId();
            case SELECTXVALUE:
                return request.getSelectXValue().getDecisionId();
            case SELECTKNOWLEDGE:
                return request.getSelectKnowledge().getDecisionId();
            case ASSIGNDAMAGE:
                return request.getAssignDamage().getDecisionId();
            case ORDERCARDS:
                return request.getOrderCards().getDecisionId();
            default:
                return "";
        }
    }

    private static boolean isValidUuid(String value) {
        if (value == null || value.isEmpty()) return false;
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean accept(UUID sender, ClientGameMessage message) {
        if (message == null || !playerId.equals(sender) || answer.isDone()) {
            return false;
        }
        // Validate against the sent request and exact decisionId rather than trusting a client's copied legality flags.
        switch (request.getPayloadCase()) {
            case SELECTFROM:
                if (message.hasSelectFromResponse()
                        && decisionId.equals(message.getSelectFromResponse().getDecisionId())
                        && message.getSelectFromResponse().getMessageType() == request.getSelectFrom().getMessageType()) {
                    Set<String> possible = new HashSet<>(request.getSelectFrom().getTargets().getPossibleTargetsList());
                    Set<String> selected = new HashSet<>(message.getSelectFromResponse().getSelectedList());
                    int count = message.getSelectFromResponse().getSelectedCount();
                    if (count >= request.getSelectFrom().getTargets().getMinTargets()
                            && count <= request.getSelectFrom().getTargets().getMaxTargets()
                            && selected.size() == count && possible.containsAll(selected)
                            && selected.stream().allMatch(PendingDecision::isValidUuid)) {
                        return answer.complete(message.getSelectFromResponse().getSelectedList().toArray(new String[0]));
                    }
                }
                break;
            case SELECTXVALUE:
                if (message.hasSelectXValueResponse()
                        && decisionId.equals(message.getSelectXValueResponse().getDecisionId())) {
                    int value = message.getSelectXValueResponse().getSelectedXValue();
                    if (value >= 0 && value <= request.getSelectXValue().getMaxXValue()) {
                        return answer.complete(value);
                    }
                }
                break;
            case SELECTKNOWLEDGE:
                if (message.hasSelectKnowledgeResponse()
                        && decisionId.equals(message.getSelectKnowledgeResponse().getDecisionId())) {
                    Types.Knowledge chosen = message.getSelectKnowledgeResponse().getSelectedKnowledge();
                    if (chosen != Types.Knowledge.NONE && chosen != Types.Knowledge.UNRECOGNIZED
                            && request.getSelectKnowledge().getKnowledgeListList().contains(chosen)) {
                        return answer.complete(chosen);
                    }
                }
                break;
            case ASSIGNDAMAGE:
                if (message.hasAssignDamageResponse()
                        && decisionId.equals(message.getAssignDamageResponse().getDecisionId())) {
                    Set<String> possible = new HashSet<>(request.getAssignDamage().getPossibleTargetsList());
                    Set<String> assigned = new HashSet<>();
                    long total = 0;
                    for (Types.DamageAssignment assignment : message.getAssignDamageResponse().getDamageAssignmentsList()) {
                        if (assignment.getDamage() < 0 || !possible.contains(assignment.getTargetId())
                                || !isValidUuid(assignment.getTargetId())
                                || !assigned.add(assignment.getTargetId())) {
                            return false;
                        }
                        total += assignment.getDamage();
                    }
                    if (total == request.getAssignDamage().getTotalDamage()) {
                        return answer.complete(message.getAssignDamageResponse().getDamageAssignmentsList().toArray(new Types.DamageAssignment[0]));
                    }
                }
                break;
            case ORDERCARDS:
                if (message.hasOrderCardsResponse()
                        && decisionId.equals(message.getOrderCardsResponse().getDecisionId())) {
                    Set<String> requested = new HashSet<>();
                    request.getOrderCards().getCardsToOrderList().forEach(card -> requested.add(card.getId()));
                    Set<String> ordered = new HashSet<>(message.getOrderCardsResponse().getOrderedCardsList());
                    if (request.getOrderCards().getForecast()) {
                        Set<String> bottom = new HashSet<>(message.getOrderCardsResponse().getBottomCardsList());
                        if (requested.size() == request.getOrderCards().getCardsToOrderCount()
                                && ordered.size() == message.getOrderCardsResponse().getOrderedCardsCount()
                                && bottom.size() == message.getOrderCardsResponse().getBottomCardsCount()
                                && java.util.Collections.disjoint(ordered, bottom)
                                && ordered.size() + bottom.size() == requested.size()
                                && requested.containsAll(ordered) && requested.containsAll(bottom)) {
                            return answer.complete(new String[][] {
                                    message.getOrderCardsResponse().getOrderedCardsList().toArray(new String[0]),
                                    message.getOrderCardsResponse().getBottomCardsList().toArray(new String[0])});
                        }
                    } else if (message.getOrderCardsResponse().getBottomCardsCount() == 0
                            && requested.size() == request.getOrderCards().getCardsToOrderCount()
                            && ordered.size() == message.getOrderCardsResponse().getOrderedCardsCount()
                            && ordered.equals(requested)) {
                        return answer.complete(message.getOrderCardsResponse().getOrderedCardsList().toArray(new String[0]));
                    }
                }
                break;
            default:
                break;
        }
        return false;
    }
}
