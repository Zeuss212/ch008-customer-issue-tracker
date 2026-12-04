CREATE TABLE sys_member (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    username     VARCHAR(50)  NOT NULL UNIQUE,
    display_name VARCHAR(50)  NOT NULL,
    role_tag     VARCHAR(30)  NOT NULL DEFAULT 'DEV',
    active       TINYINT(1)   NOT NULL DEFAULT 1,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE customer (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    name          VARCHAR(100) NOT NULL UNIQUE,
    contact_name  VARCHAR(50)  NOT NULL,
    contact_phone VARCHAR(30)  NOT NULL,
    contact_email VARCHAR(100) DEFAULT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ENABLED',
    remark        VARCHAR(500) DEFAULT NULL,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_customer_status_created (status, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE issue (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    issue_no     VARCHAR(32)  NOT NULL UNIQUE,
    customer_id  BIGINT       NOT NULL,
    title        VARCHAR(200) NOT NULL,
    description  TEXT         NOT NULL,
    category     VARCHAR(30)  NOT NULL,
    severity     VARCHAR(10)  NOT NULL,
    status       VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    assignee_id  BIGINT       DEFAULT NULL,
    version      INT          NOT NULL DEFAULT 0,
    resolved_at  DATETIME     DEFAULT NULL,
    closed_at    DATETIME     DEFAULT NULL,
    created_by   BIGINT       NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_issue_customer_created (customer_id, created_at DESC),
    KEY idx_issue_filter (status, severity, category, assignee_id, created_at DESC),
    CONSTRAINT fk_issue_customer FOREIGN KEY (customer_id) REFERENCES customer(id),
    CONSTRAINT fk_issue_assignee FOREIGN KEY (assignee_id) REFERENCES sys_member(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE issue_record (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    issue_id    BIGINT      NOT NULL,
    record_type VARCHAR(30) NOT NULL,
    from_value  VARCHAR(64) DEFAULT NULL,
    to_value    VARCHAR(64) DEFAULT NULL,
    content     TEXT        NOT NULL,
    operator_id BIGINT      NOT NULL,
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_record_issue_created (issue_id, created_at ASC),
    CONSTRAINT fk_record_issue FOREIGN KEY (issue_id) REFERENCES issue(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
