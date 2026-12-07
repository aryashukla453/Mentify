USE mentify;
INSERT INTO roles(name) VALUES ('ROLE_MENTOR');
INSERT INTO categories(name) VALUES ('Software Development'),('Data Science and AI');
INSERT INTO skills(name) VALUES ('Java'),('Python'),('Docker');
INSERT INTO users(email,password_hash,full_name,role_id,enabled) VALUES
 ('a@x','h','Asha Verma',1,1),('r@x','h','Ravi Kumar',1,1),('m@x','h','Mira Shah',1,1),('b@x','h','Busy Bee',1,1),('o@x','h','Disabled Dan',1,0),('p@x','h','Fifty% Off',1,1),('u@x','h','Under_score',1,1);
INSERT INTO mentor_profiles(user_id,job_title,company,years_experience,category_id,avg_rating,review_count,preferred_communication,accepting_requests) VALUES
 (1,'Eng','A',10,1,0,0,'ANY',1),(2,'Eng','B',3,1,0,0,'ANY',1),(3,'Eng','C',6,2,0,0,'ANY',1),(4,'Eng','D',8,1,0,0,'ANY',0),(5,'Eng','E',9,1,0,0,'ANY',1),(6,'Eng','F',1,2,0,0,'ANY',1),(7,'Eng','G',2,2,0,0,'ANY',1);
INSERT INTO mentor_skills VALUES (1,1),(1,3),(2,1),(2,2),(3,2),(4,1),(5,1);
SELECT '--- default (available, enabled) sorted by experience desc, rating desc, id' AS t;
SELECT u.full_name, m.years_experience FROM mentor_profiles m JOIN users u ON u.id=m.user_id WHERE u.enabled=1 AND m.accepting_requests=1 ORDER BY m.years_experience DESC, m.avg_rating DESC, m.id ASC LIMIT 9;
SELECT '--- name like (case-insens, partial)' AS t;
SELECT u.full_name FROM mentor_profiles m JOIN users u ON u.id=m.user_id WHERE u.enabled=1 AND lower(u.full_name) LIKE '%rav%' ESCAPE '!';
SELECT '--- literal percent' AS t;
SELECT u.full_name FROM mentor_profiles m JOIN users u ON u.id=m.user_id WHERE lower(u.full_name) LIKE '%!%%' ESCAPE '!';
SELECT '--- literal underscore' AS t;
SELECT u.full_name FROM mentor_profiles m JOIN users u ON u.id=m.user_id WHERE lower(u.full_name) LIKE '%!_%' ESCAPE '!';
SELECT '--- skills ANY (EXISTS) java or python, no duplicates, sorted by name, paged' AS t;
SELECT u.full_name FROM mentor_profiles m JOIN users u ON u.id=m.user_id
 WHERE u.enabled=1 AND m.accepting_requests=1 AND EXISTS (SELECT 1 FROM mentor_profiles m2 JOIN mentor_skills ms ON ms.mentor_profile_id=m2.id WHERE m2.id=m.id AND ms.skill_id IN (1,2))
 ORDER BY u.full_name ASC, m.id ASC LIMIT 9;
SELECT '--- count for the same filter' AS t;
SELECT count(m.id) FROM mentor_profiles m JOIN users u ON u.id=m.user_id
 WHERE u.enabled=1 AND m.accepting_requests=1 AND EXISTS (SELECT 1 FROM mentor_profiles m2 JOIN mentor_skills ms ON ms.mentor_profile_id=m2.id WHERE m2.id=m.id AND ms.skill_id IN (1,2));
SELECT '--- category + min years' AS t;
SELECT u.full_name FROM mentor_profiles m JOIN users u ON u.id=m.user_id WHERE u.enabled=1 AND m.accepting_requests=1 AND m.category_id=1 AND m.years_experience>=5;
SELECT '--- availability=all (still no disabled)' AS t;
SELECT u.full_name FROM mentor_profiles m JOIN users u ON u.id=m.user_id WHERE u.enabled=1 AND m.category_id=1 ORDER BY u.full_name;
SELECT '--- unique(user_id): second profile for same user must fail' AS t;
INSERT INTO mentor_profiles(user_id,job_title,company,years_experience,preferred_communication,avg_rating,review_count,accepting_requests) VALUES (1,'x','x',1,'ANY',0,0,1);
