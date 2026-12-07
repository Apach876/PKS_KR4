insert into roles (code, title) values
    ('USER', 'Просмотр'),
    ('SUPPORT', 'Редактирование'),
    ('ADMIN', 'Администрирование');

insert into data_centers (id, name, location, active, created_at, updated_at) values
    (gen_random_uuid(), 'MSK-1', 'Москва', true, now(), now()),
    (gen_random_uuid(), 'SPB-1', 'Санкт-Петербург', true, now(), now()),
    (gen_random_uuid(), 'EKB-1', 'Екатеринбург', true, now(), now()),
    (gen_random_uuid(), 'NSK-1', 'Новосибирск', false, now(), now());

insert into tags (id, name) values
    (gen_random_uuid(), 'production'),
    (gen_random_uuid(), 'staging'),
    (gen_random_uuid(), 'database'),
    (gen_random_uuid(), 'web'),
    (gen_random_uuid(), 'internal');
