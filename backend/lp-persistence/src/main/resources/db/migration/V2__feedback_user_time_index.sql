-- Add time-bounded user feedback and tenant metrics summary indexes for M4 closed-loop scoring
CREATE INDEX IF NOT EXISTS idx_feedback_events_tenant_user_time
    ON feedback_events (tenant_id, external_user_id, occurred_at DESC);

CREATE INDEX IF NOT EXISTS idx_feedback_events_tenant_time
    ON feedback_events (tenant_id, occurred_at DESC);
