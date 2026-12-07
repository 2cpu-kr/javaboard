-- Latest-post skins: which built-in look a board's home page widget uses (LatestSkin beans, e.g. 'basic',
-- 'gallery'), chosen per board apart from its list skin (V33). Code only, never uploaded; an unknown value shows the
-- basic skin.
ALTER TABLE boards ADD COLUMN latest_skin VARCHAR(30) DEFAULT 'basic' NOT NULL;
