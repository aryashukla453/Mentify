USE mentify;
CREATE TABLE roles (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(20) NOT NULL UNIQUE) ENGINE=InnoDB;
CREATE TABLE users (id BIGINT AUTO_INCREMENT PRIMARY KEY, email VARCHAR(150) NOT NULL UNIQUE, password_hash VARCHAR(100) NOT NULL,
  full_name VARCHAR(100) NOT NULL, role_id BIGINT NOT NULL, enabled BIT NOT NULL, FOREIGN KEY (role_id) REFERENCES roles(id)) ENGINE=InnoDB;
CREATE TABLE departments (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100) NOT NULL UNIQUE) ENGINE=InnoDB;
CREATE TABLE categories (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100) NOT NULL UNIQUE) ENGINE=InnoDB;
CREATE TABLE skills (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(80) NOT NULL UNIQUE) ENGINE=InnoDB;
CREATE TABLE mentor_profiles (id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL UNIQUE, job_title VARCHAR(100) NOT NULL,
  company VARCHAR(100) NOT NULL, bio VARCHAR(2000), qualification VARCHAR(150), years_experience INT NOT NULL, department_id BIGINT, category_id BIGINT,
  avg_rating DECIMAL(3,2) NOT NULL, review_count INT NOT NULL, preferred_communication VARCHAR(10) NOT NULL, accepting_requests BIT NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id), FOREIGN KEY (department_id) REFERENCES departments(id), FOREIGN KEY (category_id) REFERENCES categories(id)) ENGINE=InnoDB;
CREATE TABLE mentor_skills (mentor_profile_id BIGINT NOT NULL, skill_id BIGINT NOT NULL, PRIMARY KEY (mentor_profile_id, skill_id),
  FOREIGN KEY (mentor_profile_id) REFERENCES mentor_profiles(id), FOREIGN KEY (skill_id) REFERENCES skills(id)) ENGINE=InnoDB;
CREATE TABLE mentee_profiles (id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL UNIQUE, department_id BIGINT, education_level VARCHAR(30) NOT NULL,
  year_of_study INT, career_goals VARCHAR(1000), preferred_communication VARCHAR(10) NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id), FOREIGN KEY (department_id) REFERENCES departments(id)) ENGINE=InnoDB;
CREATE TABLE mentee_interests (mentee_profile_id BIGINT NOT NULL, skill_id BIGINT NOT NULL, PRIMARY KEY (mentee_profile_id, skill_id),
  FOREIGN KEY (mentee_profile_id) REFERENCES mentee_profiles(id), FOREIGN KEY (skill_id) REFERENCES skills(id)) ENGINE=InnoDB;
