ALTER TABLE sales ADD COLUMN status VARCHAR(20) DEFAULT 'ACTIVE' NOT NULL;

-- Só cancelamentos têm motivo.
ALTER TABLE sale_history ADD COLUMN reason VARCHAR(255);
