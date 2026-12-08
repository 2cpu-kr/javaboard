-- Spare columns for board skins (docs/FEATURES.md "Skin fields", docs/DB_DESIGN.md "여분 칸"): a skin that keeps its
-- own value per post (a market price, a job's closing date) declares which spare column holds it instead of adding a
-- column. Text values extra_1..extra_5, whole numbers extra_num_1..extra_num_2 (sorting and ranges, e.g. price),
-- a date extra_date_1 (e.g. a closing date). All NULL unless the post's board skin uses them; the meaning is the
-- skin's (service/board/skin), never a name shown to people. Added to the parent table, so every partition gets them.
ALTER TABLE articles ADD COLUMN extra_1 VARCHAR(255);
ALTER TABLE articles ADD COLUMN extra_2 VARCHAR(255);
ALTER TABLE articles ADD COLUMN extra_3 VARCHAR(255);
ALTER TABLE articles ADD COLUMN extra_4 VARCHAR(255);
ALTER TABLE articles ADD COLUMN extra_5 VARCHAR(255);
ALTER TABLE articles ADD COLUMN extra_num_1 BIGINT;
ALTER TABLE articles ADD COLUMN extra_num_2 BIGINT;
ALTER TABLE articles ADD COLUMN extra_date_1 DATE;

-- A board's settings for its skin (e.g. a market board's regions), written and checked by the skin; NULL for none.
ALTER TABLE boards ADD COLUMN skin_options TEXT;
