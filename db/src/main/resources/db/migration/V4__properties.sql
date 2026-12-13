-- Every setting of the app. It is read before Spring Boot starts (org.dogworld.config).
-- NULL means "not set". Secrets are stored encrypted and are never written in this file.
-- To change one: java -jar dogworld.jar settings set NAME [--encrypt], then restart.
CREATE TABLE dog_world_properties (
    prop_key    text        PRIMARY KEY,
    prop_value  text,
    encrypted   boolean     NOT NULL DEFAULT false,
    description text        NOT NULL DEFAULT '',
    updated_at  timestamptz NOT NULL DEFAULT now()
);

INSERT INTO dog_world_properties (prop_key, prop_value, encrypted, description) VALUES
    ('spring.application.name', 'dogworld', false, 'Name of the app in logs'),
    ('spring.threads.virtual.enabled', 'true', false, 'Use Java virtual threads'),
    ('spring.jpa.open-in-view', 'false', false, 'Keep database work inside the services'),
    ('spring.jpa.hibernate.ddl-auto', 'validate', false, 'Only Flyway changes the tables'),
    ('spring.mvc.problemdetails.enabled', 'true', false, 'Errors as problem+json'),
    ('spring.datasource.hikari.maximum-pool-size', '10', false, 'Most database connections'),
    ('spring.datasource.hikari.minimum-idle', '2', false, 'Connections kept ready'),
    ('spring.datasource.hikari.connection-timeout', '10000', false, 'Milliseconds to wait for a connection'),
    ('server.port', '8080', false, 'Port of the web server'),
    ('server.address', '127.0.0.1', false, 'Only this computer; Caddy or Nginx faces the internet'),
    ('server.compression.enabled', 'true', false, 'Compress replies'),
    ('server.forward-headers-strategy', 'native', false, 'Trust the client address sent by the local proxy'),
    ('logging.level.root', 'INFO', false, 'Log level'),
    ('logging.level.org.dogworld', 'INFO', false, 'Log level of this app'),
    ('management.health.mail.enabled', 'false', false, 'A mail outage does not make the app unhealthy'),

    ('dogworld.public-url', 'http://localhost:8080', false, 'Address used in links sent by email'),
    ('dogworld.privacy-notice-version', '2026-12-13-draft', false, 'Recorded when someone signs up'),
    ('dogworld.media-dir', 'media', false, 'Folder for uploaded files (not used yet)'),
    ('dogworld.bootstrap-owner-email', NULL, false, 'First OWNER, created at startup while there is none'),
    ('dogworld.bootstrap-owner-password', NULL, true, 'Its password, 10 characters or more. Empty it afterwards'),

    ('dogworld.jwt.secret', NULL, true, 'Signs access tokens. Made on the first start'),
    ('dogworld.jwt.issuer', 'dogworld', false, 'Who issued the token'),
    ('dogworld.jwt.access-ttl', '15m', false, 'How long an access token works'),
    ('dogworld.jwt.refresh-ttl', '30d', false, 'Sign-in length with "remember me"'),
    ('dogworld.jwt.short-refresh-ttl', '1d', false, 'Sign-in length without it'),
    ('dogworld.jwt.max-session', '90d', false, 'Every sign-in ends after this'),
    ('dogworld.jwt.secure-cookie', 'true', false, 'Send the cookie over HTTPS only. false for plain http development'),

    ('dogworld.sign-in.free-attempts', '3', false, 'Wrong passwords (per email and address) before delays start'),
    ('dogworld.sign-in.first-delay', '1s', false, 'First delay; it doubles with each further failure'),
    ('dogworld.sign-in.longest-delay', '15m', false, 'The delay never grows past this'),
    ('dogworld.sign-in.address-failures', '20', false, 'Wrong passwords from one address before it is locked'),
    ('dogworld.sign-in.address-lock', '15m', false, 'Counting window and lock time for one address'),

    ('dogworld.rate-limit.signup-ip', '10/1m', false, 'Attempts/time from one address'),
    ('dogworld.rate-limit.signup-email', '3/15m', false, 'Sign-ups for one email'),
    ('dogworld.rate-limit.signin-ip', '10/1m', false, 'Sign-in attempts from one address'),
    ('dogworld.rate-limit.refresh-ip', '60/1m', false, 'Token renewals from one address'),
    ('dogworld.rate-limit.verify-ip', '10/1m', false, 'Verification links from one address'),
    ('dogworld.rate-limit.reset-request-ip', '10/1m', false, 'Reset requests from one address'),
    ('dogworld.rate-limit.reset-request-email', '3/15m', false, 'Reset mails to one email'),
    ('dogworld.rate-limit.reset-ip', '10/1m', false, 'Password resets from one address'),
    ('dogworld.rate-limit.password-user', '5/15m', false, 'Password changes by one user'),
    ('dogworld.rate-limit.resend-user', '3/15m', false, 'Verification mails asked for by one user'),

    ('dogworld.email.enabled', 'false', false, 'Send real email. false sends nothing'),
    ('dogworld.email.log-links', 'false', false, 'Development only: while email is off, write links to the log'),
    ('dogworld.email.from', NULL, false, 'Sender address'),
    ('spring.mail.host', NULL, false, 'SMTP server. ZeptoMail: smtp.zeptomail.in (India) or smtp.zeptomail.com'),
    ('spring.mail.port', NULL, false, 'SMTP port. ZeptoMail and most others: 587'),
    ('spring.mail.username', NULL, false, 'SMTP user. ZeptoMail: emailapikey'),
    ('spring.mail.password', NULL, true, 'SMTP password. ZeptoMail: the send-mail token'),
    ('spring.mail.properties.mail.smtp.auth', 'true', false, 'Sign in to the SMTP server'),
    ('spring.mail.properties.mail.smtp.starttls.enable', 'true', false, 'Encrypt the connection'),
    ('spring.mail.properties.mail.smtp.starttls.required', 'true', false, 'Refuse to send unencrypted'),
    ('spring.mail.properties.mail.smtp.connectiontimeout', '10000', false, 'Milliseconds'),
    ('spring.mail.properties.mail.smtp.timeout', '10000', false, 'Milliseconds'),
    ('spring.mail.properties.mail.smtp.writetimeout', '10000', false, 'Milliseconds'),

    ('dogworld.emergency.show-unverified', 'false', false, 'Development only: show entries nobody has checked');
