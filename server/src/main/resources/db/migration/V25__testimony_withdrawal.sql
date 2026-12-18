-- Withdrawal of a testimony by its witness (AG-07, « Mes témoignages », 18 December 2026).
-- 1. testimony_submission.withdrawal_key: the public key that may withdraw it, derived on the device from the
--    witness's key for this envelope only; it tells nobody who the witness is (docs/integration/agir-temoignages.md, 12).
-- 2. published_testimony_key: the same key for a published testimony, kept as long as the publication (the submission
--    row itself goes after its retention), so that the witness can still withdraw it.
-- 3. testimony_withdrawn: the published testimonies withdrawn (public ids), so that the applications drop their copies
--    and nobody publishes them again; the date is rounded to the hour.

ALTER TABLE testimony_submission ADD COLUMN withdrawal_key TEXT CHECK (withdrawal_key IS NULL OR withdrawal_key ~ '^[0-9a-f]{64}$');

CREATE TABLE published_testimony_key (
    published_id    TEXT        PRIMARY KEY CHECK (published_id ~ '^[0-9a-f]{64}$'),
    withdrawal_key  TEXT        NOT NULL CHECK (withdrawal_key ~ '^[0-9a-f]{64}$')
);

CREATE TABLE testimony_withdrawn (
    published_id    TEXT        PRIMARY KEY CHECK (published_id ~ '^[0-9a-f]{64}$'),
    withdrawn_at    BIGINT      NOT NULL
);
