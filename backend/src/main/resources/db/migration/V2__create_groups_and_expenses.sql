-- A group of people who share expenses (e.g. "Goa Trip", "Flatmates")
CREATE TABLE groups (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    created_by  BIGINT NOT NULL REFERENCES users(id),
    created_at  TIMESTAMP NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP NOT NULL DEFAULT now()
);

-- Join table: which users belong to which group, and their role in it
CREATE TABLE group_members (
    id          BIGSERIAL PRIMARY KEY,
    group_id    BIGINT NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role        VARCHAR(20) NOT NULL DEFAULT 'MEMBER',   -- ADMIN | MEMBER
    joined_at   TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_group_member UNIQUE (group_id, user_id)
);

CREATE INDEX idx_group_members_group ON group_members (group_id);
CREATE INDEX idx_group_members_user  ON group_members (user_id);

-- Something someone paid for, within a group
CREATE TABLE expenses (
    id          BIGSERIAL PRIMARY KEY,
    group_id    BIGINT NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    paid_by     BIGINT NOT NULL REFERENCES users(id),
    description VARCHAR(255) NOT NULL,
    amount      NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    category    VARCHAR(50) NOT NULL DEFAULT 'GENERAL',
    split_type  VARCHAR(20) NOT NULL DEFAULT 'EQUAL',    -- EQUAL | PERCENTAGE | EXACT | SHARES
    expense_date DATE NOT NULL DEFAULT CURRENT_DATE,
    created_at  TIMESTAMP NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_expenses_group ON expenses (group_id);
CREATE INDEX idx_expenses_paid_by ON expenses (paid_by);
CREATE INDEX idx_expenses_date ON expenses (expense_date);

-- How much each member owes for a given expense (this is what makes splitting work)
CREATE TABLE expense_splits (
    id          BIGSERIAL PRIMARY KEY,
    expense_id  BIGINT NOT NULL REFERENCES expenses(id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL REFERENCES users(id),
    share_amount NUMERIC(12, 2) NOT NULL CHECK (share_amount >= 0),
    CONSTRAINT uq_expense_split UNIQUE (expense_id, user_id)
);

CREATE INDEX idx_expense_splits_expense ON expense_splits (expense_id);
CREATE INDEX idx_expense_splits_user ON expense_splits (user_id);
