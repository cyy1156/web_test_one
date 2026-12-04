-- =============================================================
-- 高校选课系统 · 实验一 数据库初始化脚本
-- 数据库：MySQL 8.4
-- 执行方式（在项目根目录）：
--   mysql -u root -p < db/init.sql
-- 或先登录再执行：
--   mysql -u root -p
--   source db/init.sql
--
-- 执行顺序：本脚本为唯一入口，按文件顺序执行即可。
-- 重复执行：脚本只使用 IF NOT EXISTS 与 ON DUPLICATE KEY UPDATE，
--          不会 DROP 数据库或表，不会影响同实例中的其他数据库。
--          重复执行会把两张实验表的数据恢复为下面的统一数据。
-- =============================================================

CREATE DATABASE IF NOT EXISTS course_system
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE course_system;

-- -------------------------------------------------------------
-- 学生账号表
-- student_id 使用 utf8mb4_0900_bin（二进制、NO PAD）：
-- 比较时区分大小写，也不忽略尾部空格，保证 DAO 的精确匹配。
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student_account (
    student_id   VARCHAR(32)  COLLATE utf8mb4_0900_bin NOT NULL,
    student_name VARCHAR(64)  NOT NULL,
    password     VARCHAR(128) NOT NULL,
    PRIMARY KEY (student_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 课程表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS course (
    course_id    VARCHAR(32)  COLLATE utf8mb4_0900_bin NOT NULL,
    course_name  VARCHAR(128) NOT NULL,
    teacher_name VARCHAR(64)  NOT NULL,
    credits      INT          NOT NULL,
    capacity     INT          NOT NULL,
    remaining    INT          NOT NULL,
    PRIMARY KEY (course_id),
    CONSTRAINT ck_course_credits   CHECK (credits > 0),
    CONSTRAINT ck_course_capacity  CHECK (capacity >= 0),
    CONSTRAINT ck_course_remaining CHECK (remaining >= 0 AND remaining <= capacity)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 统一实验数据（所有学生完全一致）
-- -------------------------------------------------------------
INSERT INTO student_account (student_id, student_name, password) VALUES
    ('20260001', '张三', 'demo123'),
    ('20260002', '李四', 'demo456')
AS new
ON DUPLICATE KEY UPDATE
    student_name = new.student_name,
    password     = new.password;

INSERT INTO course (course_id, course_name, teacher_name, credits, capacity, remaining) VALUES
    ('CS001', 'Web应用开发', '王老师', 3, 40, 15),
    ('CS002', '计算机网络',   '李老师', 4, 50, 8),
    ('CS003', '数据库原理',   '张老师', 3, 40, 0),
    ('CS004', '操作系统',     '刘老师', 4, 60, 20)
AS new
ON DUPLICATE KEY UPDATE
    course_name  = new.course_name,
    teacher_name = new.teacher_name,
    credits      = new.credits,
    capacity     = new.capacity,
    remaining    = new.remaining;

-- -------------------------------------------------------------
-- 实验专用数据库账号：只授予 course_system 的 SELECT 权限
--
-- 安全约定：本脚本不写真实密码，执行前把下面的 CHANGE_ME_LOCAL_PASSWORD
-- 替换成你自己设定的本地密码，并把同一个值写进 COURSE_DB_PASSWORD 环境变量。
-- 首次执行会创建账号；重复执行不会覆盖已存在账号的密码，
-- 如需改密请单独执行：
--   ALTER USER 'course_app'@'localhost' IDENTIFIED BY '你的新密码';
-- -------------------------------------------------------------
CREATE USER IF NOT EXISTS 'course_app'@'localhost' IDENTIFIED BY 'CHANGE_ME_LOCAL_PASSWORD';
GRANT SELECT ON course_system.* TO 'course_app'@'localhost';
