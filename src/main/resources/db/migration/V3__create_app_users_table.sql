CREATE TABLE app_users (
                           id BIGINT NOT NULL AUTO_INCREMENT,
                           name VARCHAR(100) NOT NULL,
                           email VARCHAR(150) NOT NULL,
                           password VARCHAR(255) NOT NULL,
                           role VARCHAR(20) NOT NULL,
                           created_at DATETIME(6) NOT NULL,

                           PRIMARY KEY (id),

                           CONSTRAINT uk_app_users_email UNIQUE (email)
);
