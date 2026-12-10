ALTER TABLE sub_module
    ALTER COLUMN module_id
        DROP NOT NULL;

ALTER TABLE codelab
    ALTER COLUMN sub_module_id
        DROP NOT NULL;

ALTER TABLE sub_module
    ALTER COLUMN position
        DROP NOT NULL;

ALTER TABLE codelab
    ALTER COLUMN position
        DROP NOT NULL;