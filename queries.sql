-- 1. Количество объектов в каждом регионе
SELECT
    r.name,
    COUNT(o.id) AS total
FROM regions r
JOIN sport_objects o ON o.region_id = r.id
GROUP BY r.id, r.name
ORDER BY total DESC, r.name;

-- 2. Среднее количество объектов на регион
SELECT AVG(total) AS average
FROM (
    SELECT COUNT(o.id) AS total
    FROM regions r
    JOIN sport_objects o ON o.region_id = r.id
    GROUP BY r.id
);

-- 3. Три региона с наибольшим количеством объектов
SELECT
    r.name,
    COUNT(o.id) AS total
FROM regions r
JOIN sport_objects o ON o.region_id = r.id
GROUP BY r.id, r.name
ORDER BY total DESC, r.name
LIMIT 3;