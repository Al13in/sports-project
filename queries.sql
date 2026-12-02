SELECT r.name, COUNT(o.id) AS total FROM regions r JOIN sport_objects o ON o.region_id=r.id GROUP BY r.id,r.name ORDER BY total DESC,r.name;

SELECT AVG(total) AS average FROM (SELECT COUNT(o.id) AS total FROM regions r JOIN sport_objects o ON o.region_id=r.id GROUP BY r.id);

SELECT r.name, COUNT(o.id) AS total FROM regions r JOIN sport_objects o ON o.region_id=r.id GROUP BY r.id,r.name ORDER BY total DESC,r.name LIMIT 3;