ALTER TABLE customers ADD COLUMN first_name VARCHAR(255);
ALTER TABLE customers ADD COLUMN last_name VARCHAR(255);

-- Keep both representations in sync while old and new application versions coexist.
CREATE FUNCTION sync_customer_names() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'INSERT' OR NEW.full_name IS DISTINCT FROM OLD.full_name THEN
        IF NEW.full_name IS NOT NULL THEN
            NEW.first_name := split_part(btrim(NEW.full_name), ' ', 1);
            NEW.last_name := btrim(substring(btrim(NEW.full_name) FROM length(NEW.first_name) + 1));
        ELSE
            NEW.full_name := btrim(NEW.first_name || ' ' || NEW.last_name);
        END IF;
    ELSE
        NEW.full_name := btrim(NEW.first_name || ' ' || NEW.last_name);
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER customers_sync_names BEFORE INSERT OR UPDATE ON customers
FOR EACH ROW EXECUTE FUNCTION sync_customer_names();
