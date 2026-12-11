package org.sourceanalysis.app.adapter.provider;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Objects;

/** Private, immutable observation of one process call; never a business or dispatch permission. */
public record CodexSubscriptionCallRecord(String invocationId, Event event, ObjectNode details) {
  public enum Event { REQUEST, OUTCOME }

  public CodexSubscriptionCallRecord {
    if (invocationId == null || invocationId.isBlank() || invocationId.length() > 128) {
      throw new IllegalArgumentException("call observation identity is invalid");
    }
    event = Objects.requireNonNull(event, "call observation event");
    details = Objects.requireNonNull(details, "call observation details").deepCopy();
  }

  @Override
  public ObjectNode details() { return details.deepCopy(); }

  public ObjectNode toJson() {
    ObjectNode result = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "codex-subscription-call-record")
        .put("event", event.name()).put("invocationId", invocationId);
    result.set("details", details.deepCopy());
    return result;
  }
}
