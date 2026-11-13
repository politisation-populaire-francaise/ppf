-- « Mon application » (D-258): the public key of the application of a team member, proven by a request
-- that the application signs with a one-time code of the back-office, so that it shows the entry « Administration » at the
-- end of its menu. A convenience only: the link opens no right. The back-office keeps its own sign-in
-- (passkey) and its tunnel; this key is never used to recognise the author of a content (that is
-- team_account.nostr_pubkey, set by two people).
--
-- Retention (docs/REGISTRE_DONNEES.md): until the member removes the link, or until the account is
-- removed (deleted with it). A suspended account keeps its line, unusable: the application is answered
-- as if no link existed.
CREATE TABLE team_app_link (
    account_id UUID        PRIMARY KEY REFERENCES team_account (id) ON DELETE CASCADE,
    app_pubkey TEXT        NOT NULL UNIQUE CHECK (app_pubkey ~ '^[0-9a-f]{64}$'),
    linked_at  TIMESTAMPTZ NOT NULL
);
