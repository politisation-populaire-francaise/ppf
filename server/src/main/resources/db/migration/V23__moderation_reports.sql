-- Moderation of reported contents (contract docs/integration/back-office.md, section 9, step 2; D-250 to D-254).
--
-- One row of moderation_item = one reported content waiting for (or having received) a human decision. The three
-- origins of a report meet here:
--   user : the cases of M30 of sub-type `report` (contact_case.report_content, V21). They are NOT copied: the queue
--          counts them where they are, by the address of the content. The server still never learns who reported.
--   team : a moderator reports a content from the back-office (moderation_report, origin `team`).
--   ai   : an alert of an automated tool (moderation_report, origin `ai`, level `orange` or `rouge`).
-- Nothing here holds the text of a content, an IP address or anything about a citizen who reports.

CREATE TABLE moderation_item (
    id                  UUID        PRIMARY KEY,
    -- The one canonical address of the content: its stable address when it has one (`<kind>:<author key>:<identifier>`,
    -- or `<kind>:<author key>` for a replaceable content such as a profile), `<kind>:<event id>` otherwise. Already public.
    content_address     TEXT        NOT NULL CHECK (length(content_address) BETWEEN 3 AND 300),
    status              TEXT        NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'decided')),
    -- The first report (the internal deadline counts from it).
    created_at          TIMESTAMPTZ NOT NULL,
    -- The highest level an automated tool gave, if any (the item then says « outil automatisé »).
    ai_level            TEXT        CHECK (ai_level IN ('orange', 'rouge')),
    -- The human decision: keep (maintenir), hide (masquer), remove (retirer).
    decision            TEXT        CHECK (decision IN ('keep', 'hide', 'remove')),
    -- The motive of the content charter (cahier des charges, 9.3), a stable code; null for `keep`.
    decision_motive     TEXT        CHECK (decision_motive IS NULL OR decision_motive ~ '^[a-z_]{1,40}$'),
    decision_reason     TEXT        CHECK (decision_reason IS NULL OR length(decision_reason) <= 1000),
    decided_by          UUID,
    decided_at          TIMESTAMPTZ,
    -- The version of the content the decision was taken on (the id of the event then in place): a decision to keep
    -- says nothing of a later version.
    decided_event_id    TEXT        CHECK (decided_event_id IS NULL OR decided_event_id ~ '^[0-9a-f]{64}$'),
    -- How many reports the decision answered (the cases of the citizens are closed with it).
    reports_at_decision INTEGER,
    -- An appeal examined by another member gave the content back.
    overturned_by       UUID,
    overturned_at       TIMESTAMPTZ,
    -- The alerts of the dashboard posted for this item (one for a new content, one more for a first red alert).
    alert_id            UUID,
    red_alert_id        UUID,
    -- PHAROS: the report is made on the official site by a member; only its date and file number are kept here.
    pharos_on           DATE,
    pharos_reference    TEXT        CHECK (pharos_reference IS NULL OR pharos_reference ~ '^[A-Za-z0-9 ./_-]{1,60}$'),
    pharos_by           UUID,
    pharos_recorded_at  TIMESTAMPTZ,
    CHECK ((status = 'decided') = (decision IS NOT NULL)),
    CHECK ((decision IS NULL) = (decided_at IS NULL)),
    CHECK ((decision IS NULL) = (decided_by IS NULL)),
    CHECK ((pharos_on IS NULL) = (pharos_reference IS NULL))
);

-- One open item per content: every new report of the same content joins it.
CREATE UNIQUE INDEX moderation_item_open_idx ON moderation_item (content_address) WHERE status = 'open';
CREATE INDEX moderation_item_decided_idx ON moderation_item (decided_at DESC) WHERE status = 'decided';
CREATE INDEX moderation_item_address_idx ON moderation_item (content_address);

-- The reports of the team and of the automated tools (those of the citizens stay in contact_case).
CREATE TABLE moderation_report (
    id         UUID        PRIMARY KEY,
    item_id    UUID        NOT NULL REFERENCES moderation_item (id) ON DELETE CASCADE,
    origin     TEXT        NOT NULL CHECK (origin IN ('team', 'ai')),
    -- The same codes as the reports of the citizens (V21).
    reason     TEXT        NOT NULL CHECK (reason IN ('illicite', 'haine', 'donnees-personnelles', 'tromperie', 'spam', 'autre')),
    ai_level   TEXT        CHECK (ai_level IN ('orange', 'rouge')),
    -- The team account that reported (origin `team`).
    reporter   UUID,
    -- team: a short note of the moderator; ai: the name of the tool. Never the text of the content.
    note       TEXT        CHECK (note IS NULL OR length(note) <= 500),
    created_at TIMESTAMPTZ NOT NULL,
    CHECK ((origin = 'ai') = (ai_level IS NOT NULL)),
    CHECK ((origin = 'team') = (reporter IS NOT NULL))
);

CREATE INDEX moderation_report_item_idx ON moderation_report (item_id);

-- The contents no longer served to the public: masked for a time by a red alert of an automated tool (until the human
-- decision), hidden or removed by a decision. The event itself stays in `events` (proof, legal register, appeal);
-- EventRepository leaves these rows out of every reading. One row per content.
CREATE TABLE moderation_withheld (
    content_address TEXT        PRIMARY KEY CHECK (length(content_address) BETWEEN 3 AND 300),
    -- The item whose alert or decision withholds the content. On purpose not a foreign key: purging old items must
    -- never serve a hidden or removed content again.
    item_id         UUID,
    -- The event withheld by its id, and/or every version published at this address (events.address).
    event_id        TEXT        CHECK (event_id ~ '^[0-9a-f]{64}$'),
    address         TEXT        CHECK (address IS NULL OR length(address) <= 300),
    state           TEXT        NOT NULL CHECK (state IN ('provisional', 'hidden', 'removed')),
    since           TIMESTAMPTZ NOT NULL,
    CHECK (event_id IS NOT NULL OR address IS NOT NULL)
);

CREATE INDEX moderation_withheld_event_idx ON moderation_withheld (event_id) WHERE event_id IS NOT NULL;
CREATE INDEX moderation_withheld_address_idx ON moderation_withheld (address) WHERE address IS NOT NULL;

-- The appeals: a claim of M30 with the motive `moderation_decision`, linked by a moderator to the decision it contests
-- (the text of the claim is encrypted: the server cannot link it itself), then examined by another member than the
-- one who decided.
CREATE TABLE moderation_appeal (
    case_number TEXT        PRIMARY KEY REFERENCES contact_case (number) ON DELETE CASCADE,
    item_id     UUID        NOT NULL REFERENCES moderation_item (id) ON DELETE CASCADE,
    -- The members named and the reason are removed when the claim is anonymised (5 years after its closing); the
    -- outcome and the dates stay.
    linked_by   UUID,
    linked_at   TIMESTAMPTZ NOT NULL,
    outcome     TEXT        CHECK (outcome IN ('upheld', 'overturned')),
    decided_by  UUID,
    decided_at  TIMESTAMPTZ,
    reason      TEXT        CHECK (reason IS NULL OR length(reason) <= 1000),
    CHECK ((outcome IS NULL) = (decided_at IS NULL)),
    CHECK (outcome IS NOT NULL OR decided_by IS NULL)
);
