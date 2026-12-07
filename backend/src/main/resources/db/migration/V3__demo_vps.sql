insert into vps (id, external_id, name, os, status, core_count, backup_enabled, risk, data_center_id, archived, version, created_at, updated_at)
select gen_random_uuid(), d.ext, d.nm, d.os, d.st, d.cores, d.bk,
       case when not d.bk and d.cores >= 8 then 'HIGH'
            when not d.bk or d.cores >= 16 then 'MEDIUM'
            else 'LOW' end,
       (select id from data_centers where name = d.dc), d.arch, 0,
       now() - (d.age || ' days')::interval, now() - (d.age || ' days')::interval
from (values
    ('VPS-0001', 'web-front-01',   'UBUNTU',  'RUNNING', 4,  true,  'MSK-1', false, 40),
    ('VPS-0002', 'web-front-02',   'UBUNTU',  'RUNNING', 4,  true,  'MSK-1', false, 39),
    ('VPS-0003', 'db-main',        'DEBIAN',  'RUNNING', 16, true,  'MSK-1', false, 35),
    ('VPS-0004', 'db-replica',     'DEBIAN',  'RUNNING', 8,  false, 'SPB-1', false, 30),
    ('VPS-0005', 'build-agent',    'UBUNTU',  'STOPPED', 8,  false, 'SPB-1', false, 25),
    ('VPS-0006', 'win-rdp',        'WINDOWS', 'RUNNING', 2,  false, 'EKB-1', false, 20),
    ('VPS-0007', 'staging-api',    'DEBIAN',  'RUNNING', 2,  true,  'EKB-1', false, 15),
    ('VPS-0008', 'monitoring',     'UBUNTU',  'RUNNING', 4,  false, 'MSK-1', false, 10),
    ('VPS-0009', 'legacy-erp',     'WINDOWS', 'STOPPED', 32, false, 'SPB-1', true,  60),
    ('VPS-0010', 'old-proxy',      'DEBIAN',  'STOPPED', 1,  false, 'EKB-1', true,  90)
) as d(ext, nm, os, st, cores, bk, dc, arch, age);

insert into vps_tags (vps_id, tag_id)
select v.id, t.id
from (values
    ('VPS-0001', 'production'), ('VPS-0001', 'web'),
    ('VPS-0002', 'production'), ('VPS-0002', 'web'),
    ('VPS-0003', 'production'), ('VPS-0003', 'database'),
    ('VPS-0004', 'database'),
    ('VPS-0005', 'internal'),
    ('VPS-0006', 'internal'),
    ('VPS-0007', 'staging'), ('VPS-0007', 'web'),
    ('VPS-0008', 'internal'), ('VPS-0008', 'production')
) as m(ext, tag)
join vps v on v.external_id = m.ext
join tags t on t.name = m.tag;
