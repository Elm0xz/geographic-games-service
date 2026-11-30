ALTER TABLE game
    ADD reset_timezone TEXT;

UPDATE game
SET reset_timezone = 'Europe/Warsaw';

ALTER TABLE game
    ALTER COLUMN reset_timezone SET NOT NULL;
