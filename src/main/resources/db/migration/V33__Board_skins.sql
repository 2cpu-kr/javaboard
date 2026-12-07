-- Board skins: which built-in look a board's list uses (BoardSkin beans, e.g. 'basic', 'gallery'). Skins are code
-- in the application, never uploaded; an unknown value shows the basic skin.
ALTER TABLE boards ADD COLUMN skin VARCHAR(30) DEFAULT 'basic' NOT NULL;
