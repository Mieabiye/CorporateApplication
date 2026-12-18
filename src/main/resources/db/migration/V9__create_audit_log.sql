CREATE TABLE audit_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL REFERENCES users(id),

    action VARCHAR(100) NOT NULL,

    order_id UUID NOT NULL,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_log_user_id
ON audit_log(user_id);

CREATE INDEX idx_audit_log_order_id
ON audit_log(order_id);