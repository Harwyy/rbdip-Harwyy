UPDATE customers
SET first_name = CASE
        WHEN position(' ' IN btrim(full_name)) = 0 THEN btrim(full_name)
        ELSE split_part(btrim(full_name), ' ', 1)
    END,
    last_name = CASE
        WHEN position(' ' IN btrim(full_name)) = 0 THEN ''
        ELSE btrim(substring(btrim(full_name) FROM position(' ' IN btrim(full_name)) + 1))
    END;

ALTER TABLE customers ALTER COLUMN first_name SET NOT NULL;
ALTER TABLE customers ALTER COLUMN last_name SET NOT NULL;
