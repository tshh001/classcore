ALTER TABLE discussion
    ADD COLUMN close_reason TEXT NULL;

ALTER TABLE vote
    ADD COLUMN close_reason TEXT NULL;

ALTER TABLE quiz
    ADD COLUMN close_reason TEXT NULL;
