CREATE TABLE IF NOT EXISTS user_notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL,
    notification_type VARCHAR(64) NOT NULL
);

CREATE TABLE IF NOT EXISTS notification_category (
    code VARCHAR(32) PRIMARY KEY,
    description VARCHAR(255)
);

INSERT INTO notification_category (code, description) VALUES
    ('A', 'Category A'),
    ('B', 'Category B');


CREATE TABLE IF NOT EXISTS notification_type_category (
    notification_type VARCHAR(64) PRIMARY KEY,
    category_code VARCHAR(32) NOT NULL REFERENCES notification_category(code)
);

INSERT INTO notification_type_category (notification_type, category_code) VALUES
    ('type1', 'A'),
    ('type2', 'A'),
    ('type3', 'A'),
    ('type4', 'B'),
    ('type5', 'B'),
    ('type6', 'A');


CREATE TABLE IF NOT EXISTS user_category_subscription (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL,
    category_code VARCHAR(32) NOT NULL REFERENCES notification_category(code),
    CONSTRAINT uq_user_category UNIQUE (user_id, category_code)
);
