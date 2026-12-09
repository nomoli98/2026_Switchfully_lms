ALTER TABLE sub_module
    ALTER COLUMN module_id
        DROP NOT NULL;

ALTER TABLE codelab
    ALTER COLUMN sub_module_id
        DROP NOT NULL;